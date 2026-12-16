package fr.lns.agripartage.atelier;

import fr.lns.agripartage.bon.BonDeTravail;
import fr.lns.agripartage.facture.Facture;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.salarie.Salarie;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Intervention de l'atelier sur un matériel, faite par un salarié.
 * <p>
 * Une réparation après casse indique le bon de travail pendant lequel elle a eu lieu ; sa franchise est
 * refacturée à l'exploitation de ce bon (F10).
 */
@Entity
public class Intervention {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 12)
    private String numero;

    @Column(nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private TypeIntervention type;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal dureeHeures;

    @Column(length = 1000)
    private String description;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "materiel_id", nullable = false)
    private Materiel materiel;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "intervenant_id", nullable = false)
    private Salarie intervenant;

    // Composition : une ligne « pièce utilisée » n'existe pas sans son intervention.
    @OneToMany(mappedBy = "intervention", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PieceUtilisee> piecesUtilisees = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bon_origine_id")
    private BonDeTravail bonOrigine;

    @Column(precision = 10, scale = 2)
    private BigDecimal montantFranchise;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "facture_id")
    private Facture facture;

    protected Intervention() {
        // réservé à JPA
    }

    public Intervention(String numero, LocalDate date, TypeIntervention type, BigDecimal dureeHeures,
                        String description, Materiel materiel, Salarie intervenant) {
        this(numero, date, type, dureeHeures, description, materiel, intervenant, null);
    }

    public Intervention(String numero, LocalDate date, TypeIntervention type, BigDecimal dureeHeures,
                        String description, Materiel materiel, Salarie intervenant, BonDeTravail bonOrigine) {
        if (date == null || type == null || materiel == null || intervenant == null) {
            throw new IllegalArgumentException("La date, le type, le matériel et l'intervenant sont obligatoires");
        }
        if (dureeHeures == null || dureeHeures.signum() <= 0) {
            throw new IllegalArgumentException("La durée doit être positive");
        }
        if (type == TypeIntervention.REPARATION_CASSE && bonOrigine == null) {
            throw new IllegalArgumentException(
                    "Une réparation après casse doit indiquer son bon de travail d'origine");
        }
        if (type != TypeIntervention.REPARATION_CASSE && bonOrigine != null) {
            throw new IllegalArgumentException("Seule une réparation après casse a un bon de travail d'origine");
        }
        if (bonOrigine != null && !bonOrigine.getMateriel().estLeMemeQue(materiel)) {
            throw new IllegalArgumentException("Le bon d'origine porte sur un autre matériel");
        }

        this.numero = numero;
        this.date = date;
        this.type = type;
        this.dureeHeures = dureeHeures;
        this.description = description;
        this.materiel = materiel;
        this.intervenant = intervenant;
        this.bonOrigine = bonOrigine;
        materiel.enregistrer(this);
    }

    public void appliquerFranchise(BigDecimal montant) {
        if (type != TypeIntervention.REPARATION_CASSE) {
            throw new IllegalStateException("Seule une réparation après casse peut avoir une franchise");
        }
        if (montant == null || montant.signum() <= 0) {
            throw new IllegalArgumentException("La franchise doit être strictement positive");
        }
        if (estRefacturee()) {
            throw new IllegalStateException("La franchise " + numero + " est déjà facturée");
        }
        this.montantFranchise = montant;
    }

    public boolean estRefacturee() {
        return facture != null;
    }

    public void facturerSur(Facture f) {
        if (estRefacturee()) {
            throw new IllegalStateException("La franchise " + numero + " est déjà facturée");
        }
        this.facture = f;
    }

    /** Retire la pièce du stock et l'ajoute à l'intervention ; cumule si la pièce est déjà utilisée. */
    public PieceUtilisee utiliserPiece(Piece piece, int quantite) {
        if (piece == null) {
            throw new IllegalArgumentException("La pièce est obligatoire");
        }
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité doit être positive");
        }
        piece.retirerDuStock(quantite);   // lève IllegalStateException si le stock est insuffisant
        PieceUtilisee ligne = piecesUtilisees.stream()
                .filter(pu -> pu.concerne(piece))
                .findFirst()
                .orElseGet(() -> {
                    PieceUtilisee nouvelle = new PieceUtilisee(this, piece);
                    piecesUtilisees.add(nouvelle);
                    return nouvelle;
                });
        ligne.ajouter(quantite);
        return ligne;
    }

    /** Somme des quantités × prix unitaires des pièces utilisées (tableau 3.3 du sujet). */
    public BigDecimal coutPieces() {
        return piecesUtilisees.stream()
                .map(PieceUtilisee::cout)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() { return id; }
    public String getNumero() { return numero; }
    public LocalDate getDate() { return date; }
    public TypeIntervention getType() { return type; }
    public BigDecimal getDureeHeures() { return dureeHeures; }
    public String getDescription() { return description; }
    public Materiel getMateriel() { return materiel; }
    public Salarie getIntervenant() { return intervenant; }
    public BonDeTravail getBonOrigine() { return bonOrigine; }
    public BigDecimal getMontantFranchise() { return montantFranchise; }
    public Facture getFacture() { return facture; }
    public List<PieceUtilisee> getPiecesUtilisees() { return Collections.unmodifiableList(piecesUtilisees); }
}
