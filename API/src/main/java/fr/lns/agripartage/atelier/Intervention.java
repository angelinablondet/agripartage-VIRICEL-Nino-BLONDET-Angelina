package fr.lns.agripartage.atelier;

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
 * La réparation après casse (bon de travail d'origine, franchise) est ajoutée avec F08.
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

    protected Intervention() {
        // réservé à JPA
    }

    public Intervention(String numero, LocalDate date, TypeIntervention type, BigDecimal dureeHeures,
                        String description, Materiel materiel, Salarie intervenant) {
        if (date == null || type == null || materiel == null || intervenant == null) {
            throw new IllegalArgumentException("La date, le type, le matériel et l'intervenant sont obligatoires");
        }
        if (dureeHeures == null || dureeHeures.signum() <= 0) {
            throw new IllegalArgumentException("La durée doit être positive");
        }
        if (type == TypeIntervention.REPARATION_CASSE) {
            throw new IllegalArgumentException(
                    "Une réparation après casse doit indiquer son bon de travail d'origine (disponible avec F08)");
        }
        this.numero = numero;
        this.date = date;
        this.type = type;
        this.dureeHeures = dureeHeures;
        this.description = description;
        this.materiel = materiel;
        this.intervenant = intervenant;
        materiel.enregistrer(this);   // garde Materiel.interventions à jour (coutEntretien)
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
    public List<PieceUtilisee> getPiecesUtilisees() { return Collections.unmodifiableList(piecesUtilisees); }
}
