package fr.lns.agripartage.materiel;

import fr.lns.agripartage.atelier.Intervention;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.categorie.Categorie;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;

@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)   // une seule table « materiel »
@DiscriminatorColumn(name = "famille", length = 20)      // colonne qui dit « qui est qui »
public abstract class Materiel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String numeroInventaire;

    @Column(nullable = false)
    private String designation;

    private String marque;

    private String modele;

    private LocalDate dateAchat;

    @Column(precision = 12, scale = 2)
    private BigDecimal prixAchat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EtatMateriel etat = EtatMateriel.DISPONIBLE;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "categorie_id", nullable = false)
    private Categorie categorie;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "responsable_id", nullable = false)
    private Agriculteur responsable;

    // F09 : côté inverse de Intervention.materiel (sert au coût d'entretien annuel).
    @OneToMany(mappedBy = "materiel")
    private List<Intervention> interventions = new ArrayList<>();

    protected Materiel() {
        // réservé à JPA
    }

    protected Materiel(String numeroInventaire, String designation, String marque, String modele,
                       LocalDate dateAchat, BigDecimal prixAchat,
                       Categorie categorie, Agriculteur responsable) {
        if (numeroInventaire == null || numeroInventaire.isBlank()) {
            throw new IllegalArgumentException("Le numéro d'inventaire est obligatoire");
        }
        if (designation == null || designation.isBlank()) {
            throw new IllegalArgumentException("La désignation est obligatoire");
        }
        if (prixAchat != null && prixAchat.signum() < 0) {
            throw new IllegalArgumentException("Le prix d'achat ne peut pas être négatif");
        }
        if (categorie == null) {
            throw new IllegalArgumentException("La catégorie est obligatoire");
        }
        if (responsable == null) {
            throw new IllegalArgumentException("Le responsable est obligatoire");
        }
        this.numeroInventaire = numeroInventaire;
        this.designation = designation;
        this.marque = marque;
        this.modele = modele;
        this.dateAchat = dateAchat;
        this.prixAchat = prixAchat;
        this.categorie = categorie;
        this.responsable = responsable;
    }

    /** Polymorphisme : chaque sous-classe répond (évite les « instanceof »). */
    public abstract boolean aUnCompteurHoraire();

    /** Valeur de la colonne « famille » (AUTOMOTEUR ou OUTIL_ATTELE), sans instanceof. */
    public abstract String getFamille();

    public void changerEtat(EtatMateriel nouvelEtat) {
        if (nouvelEtat == null) {
            throw new IllegalArgumentException("L'état est obligatoire");
        }
        if (etat == EtatMateriel.REFORME) {
            throw new IllegalStateException("Le matériel " + numeroInventaire + " est réformé");
        }
        this.etat = nouvelEtat;
    }

    /** Réservée au constructeur d'Intervention, pour garder les deux côtés à jour (publique car Intervention est dans un autre paquetage). */
    public void enregistrer(Intervention intervention) {
        interventions.add(intervention);
    }

    /** F09 — somme du coût des pièces de toutes les interventions de l'année (tableau 3.3 du sujet). */
    public BigDecimal coutEntretien(int annee) {
        return interventions.stream()
                .filter(i -> i.getDate().getYear() == annee)
                .map(Intervention::coutPieces)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean estDisponible() {
        return etat == EtatMateriel.DISPONIBLE;
    }

        /** Seul un automoteur a un compteur horaire (Automoteur redéfinit cette méthode). */
    public void mettreAJourCompteur(BigDecimal nouveauCompteur) {
        throw new IllegalStateException("Le matériel " + numeroInventaire + " n'a pas de compteur horaire");
    }

    public boolean estLeMemeQue(Materiel autre) {
        if (autre == null) {
            return false;
        }
        if (this == autre) {
            return true;
        }
        return id != null && id.equals(autre.getId());
    }

    public void changerResponsable(Agriculteur nouveauResponsable) {
        if (nouveauResponsable == null) {
            throw new IllegalArgumentException("Le responsable est obligatoire");
        }
        this.responsable = nouveauResponsable;
    }

    // ----- Attributs propres aux familles : nuls par défaut, redéfinis par les sous-classes.
    // (Appelés sur l'objet lui-même : fonctionne aussi à travers un proxy Hibernate.)

    public Integer getPuissanceCh() {
        return null;
    }

    public BigDecimal getCompteurHoraire() {
        return null;
    }

    public String getImmatriculation() {
        return null;
    }

    public BigDecimal getLargeurTravailM() {
        return null;
    }

    public Integer getPuissanceMiniTracteurCh() {
        return null;
    }

    public Long getId() {
        return id;
    }

    public String getNumeroInventaire() {
        return numeroInventaire;
    }

    public String getDesignation() {
        return designation;
    }

    public String getMarque() {
        return marque;
    }

    public String getModele() {
        return modele;
    }

    public LocalDate getDateAchat() {
        return dateAchat;
    }

    public BigDecimal getPrixAchat() {
        return prixAchat;
    }

    public EtatMateriel getEtat() {
        return etat;
    }

    public Categorie getCategorie() {
        return categorie;
    }

    public Agriculteur getResponsable() {
        return responsable;
    }
}
