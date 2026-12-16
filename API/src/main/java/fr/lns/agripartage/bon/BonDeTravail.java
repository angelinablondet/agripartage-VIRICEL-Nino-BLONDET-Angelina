package fr.lns.agripartage.bon;

import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.facture.Facture;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.reservation.Reservation;
import fr.lns.agripartage.salarie.Salarie;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Pièce justificative de la facture : ce qui a réellement été fait après une utilisation. */
@Entity
public class BonDeTravail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String numero;

    @Column(name = "date_bon", nullable = false)
    private LocalDate date;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal quantite;   // heures, hectares ou jours selon la catégorie

    @Column(nullable = false, length = 80)
    private String commune;

    @Column(length = 500)
    private String observations;   // 0..1

    @Column(precision = 10, scale = 1)
    private BigDecimal compteurDepart;   // automoteur uniquement

    @Column(precision = 10, scale = 1)
    private BigDecimal compteurRetour;

    @Column(precision = 5, scale = 2)
    private BigDecimal heuresChauffeur;   // 0..1

    @Column(precision = 6, scale = 2)
    private BigDecimal tauxHoraireChauffeur;   // taux « figé » au moment de la saisie (voir F05)

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "materiel_id", nullable = false)
    private Materiel materiel;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "redacteur_id", nullable = false)
    private Agriculteur redacteur;

    @ManyToOne(fetch = FetchType.LAZY)   // facultatif : bon de dépannage
    @JoinColumn(name = "reservation_id")
    private Reservation reservation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chauffeur_id")
    private Salarie chauffeur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "facture_id")
    private Facture facture;

    @Column(name = "facture_id")
    private Long factureId;

    protected BonDeTravail() {
        // réservé à JPA
    }

    public BonDeTravail(String numero, LocalDate date, Materiel materiel, Agriculteur redacteur,
                        BigDecimal quantite, String commune,
                        BigDecimal compteurDepart, BigDecimal compteurRetour) {
        if (numero == null || numero.isBlank() || numero.length() > 10) {
            throw new IllegalArgumentException("Le numéro du bon est obligatoire (10 caractères maximum)");
        }
        if (date == null) {
            throw new IllegalArgumentException("La date du bon est obligatoire");
        }
        if (materiel == null) {
            throw new IllegalArgumentException("Le matériel est obligatoire");
        }
        if (redacteur == null) {
            throw new IllegalArgumentException("Le rédacteur est obligatoire");
        }
        if (commune == null || commune.isBlank()) {
            throw new IllegalArgumentException("La commune est obligatoire");
        }
        verifierQuantite(quantite);
        verifierCompteurs(materiel, compteurDepart, compteurRetour);
        this.numero = numero;
        this.date = date;
        this.materiel = materiel;
        this.redacteur = redacteur;
        this.quantite = quantite;
        this.commune = commune;
        this.compteurDepart = compteurDepart;
        this.compteurRetour = compteurRetour;
    }

    private static void verifierQuantite(BigDecimal quantite) {
        if (quantite == null || quantite.signum() <= 0) {
            throw new IllegalArgumentException("La quantité doit être strictement positive");
        }
    }

    /** Polymorphisme : on demande au matériel s'il a un compteur horaire, sans instanceof. */
    private static void verifierCompteurs(Materiel materiel, BigDecimal depart, BigDecimal retour) {
        if (materiel.aUnCompteurHoraire()) {
            if (depart == null || retour == null) {
                throw new IllegalArgumentException("Compteurs de départ et de retour obligatoires");
            }
            if (retour.compareTo(depart) < 0) {
                throw new IllegalArgumentException("Le compteur de retour est inférieur au départ");
            }
        } else if (depart != null || retour != null) {
            throw new IllegalArgumentException("Un outil attelé n'a pas de compteur horaire");
        }
    }

    public void noter(String nouvellesObservations) {
        if (nouvellesObservations != null && nouvellesObservations.length() > 500) {
            throw new IllegalArgumentException("Les observations sont limitées à 500 caractères");
        }
        this.observations = nouvellesObservations;
    }

    public void affecterChauffeur(Salarie salarie, BigDecimal heures) {
        if (chauffeur != null) {
            throw new IllegalStateException("Un chauffeur est déjà affecté à ce bon");
        }
        if (salarie == null) {
            throw new IllegalArgumentException("Le chauffeur est obligatoire");
        }
        if (!salarie.peutConduire()) {
            throw new IllegalArgumentException(salarie.getMatricule() + " n'est pas chauffeur");
        }
        if (heures == null || heures.signum() <= 0) {
            throw new IllegalArgumentException("Le nombre d'heures du chauffeur doit être positif");
        }
        this.chauffeur = salarie;
        this.heuresChauffeur = heures;
        this.tauxHoraireChauffeur = salarie.getTauxHoraire();   // on fige le taux du jour
    }

    public void rattacher(Reservation r) {
        if (r == null) {
            throw new IllegalArgumentException("La réservation est obligatoire");
        }
        if (!r.estConfirmee()) {
            throw new IllegalArgumentException("La réservation n'est pas confirmée");
        }
        if (!r.getMateriel().estLeMemeQue(materiel)) {
            throw new IllegalArgumentException("La réservation porte sur un autre matériel");
        }
        boolean dansLaPeriode = !date.isBefore(r.getDebut().toLocalDate())
                && !date.isAfter(r.getFin().toLocalDate());
        if (!dansLaPeriode) {
            throw new IllegalArgumentException("La date du bon est hors de la période réservée");
        }
        this.reservation = r;
        r.ajouterBon(this);
    }

    /** Correction d'un bon : interdite une fois facturé (IllegalStateException -> 409). */
    public void corriger(BigDecimal nouvelleQuantite, String nouvelleCommune, String nouvellesObservations,
                         BigDecimal nouveauCompteurDepart, BigDecimal nouveauCompteurRetour) {
        if (estFacture()) {
            throw new IllegalStateException("Le bon " + numero + " est déjà facturé : correction impossible");
        }
        if (nouvelleCommune == null || nouvelleCommune.isBlank()) {
            throw new IllegalArgumentException("La commune est obligatoire");
        }
        verifierQuantite(nouvelleQuantite);
        verifierCompteurs(materiel, nouveauCompteurDepart, nouveauCompteurRetour);
        noter(nouvellesObservations);
        this.quantite = nouvelleQuantite;
        this.commune = nouvelleCommune;
        this.compteurDepart = nouveauCompteurDepart;
        this.compteurRetour = nouveauCompteurRetour;
    }

    public BigDecimal montantHT() {
        // Tarif de l'ANNÉE DU BON, jamais celui de l'année en cours.
        BigDecimal prix = materiel.getCategorie().tarifPour(date.getYear()).getPrixUnitaireHT();
        BigDecimal montant = quantite.multiply(prix);
        if (chauffeur != null) {
            montant = montant.add(heuresChauffeur.multiply(tauxHoraireChauffeur));
        }
        return montant.setScale(2, RoundingMode.HALF_UP);
    }

    public boolean estFacture() {
        return factureId != null;
    }

    public void facturerSur(Facture f) {
        if (estFacture()) {
            throw new IllegalStateException("Le bon " + numero + " est déjà facturé");
        }
        this.facture = f;
    }

    public BigDecimal prixUnitaireHT() {
        return materiel.getCategorie().tarifPour(date.getYear()).getPrixUnitaireHT();
    }

    public BigDecimal montantMachineHT() {
        return quantite.multiply(prixUnitaireHT()).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal montantChauffeurHT() {
        if (chauffeur == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        return heuresChauffeur.multiply(tauxHoraireChauffeur).setScale(2, RoundingMode.HALF_UP);
    }
    
    /** F10 : appelée quand une facture reprend ce bon (remplacée par un rattachement à Facture). */
    void marquerFacture(Long idFacture) {
        this.factureId = idFacture;
    }

    public Long getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public LocalDate getDate() {
        return date;
    }

    public BigDecimal getQuantite() {
        return quantite;
    }

    public String getCommune() {
        return commune;
    }

    public String getObservations() {
        return observations;
    }

    public BigDecimal getCompteurDepart() {
        return compteurDepart;
    }

    public BigDecimal getCompteurRetour() {
        return compteurRetour;
    }

    public BigDecimal getHeuresChauffeur() {
        return heuresChauffeur;
    }

    public BigDecimal getTauxHoraireChauffeur() {
        return tauxHoraireChauffeur;
    }

    public Materiel getMateriel() {
        return materiel;
    }

    public Agriculteur getRedacteur() {
        return redacteur;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public Salarie getChauffeur() {
        return chauffeur;
    }

    public Long getFactureId() {
        return factureId;
    }
}
