package fr.lns.agripartage.reservation;

import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.quota.QuotaAnnuel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import fr.lns.agripartage.bon.BonDeTravail;
import jakarta.persistence.OneToMany;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(indexes = @Index(name = "idx_reservation_planning", columnList = "materiel_id, debut, fin"))
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "materiel_id", nullable = false)
    private Materiel materiel;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "demandeur_id", nullable = false)
    private Agriculteur demandeur;

    @Column(nullable = false)
    private LocalDateTime dateHeureDemande;   // « premier arrivé, premier servi »

    @Column(nullable = false)
    private LocalDateTime debut;

    @Column(nullable = false)
    private LocalDateTime fin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatutReservation statut;

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal heuresHorsQuota = BigDecimal.ZERO;

    /** Quota sur lequel les heures sont décomptées (nul si l'exploitation n'en a pas défini). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quota_id")
    private QuotaAnnuel quota;

        /** Côté inverse de BonDeTravail.reservation : une réservation peut donner plusieurs bons. */
    @OneToMany(mappedBy = "reservation")
    private List<BonDeTravail> bons = new ArrayList<>();

    protected Reservation() {
        // réservé à JPA
    }

    public Reservation(Materiel materiel, Agriculteur demandeur, LocalDateTime debut, LocalDateTime fin) {
        if (materiel == null) {
            throw new IllegalArgumentException("Le matériel est obligatoire");
        }
        if (demandeur == null) {
            throw new IllegalArgumentException("Le demandeur est obligatoire");
        }
        if (debut == null || fin == null || !fin.isAfter(debut)) {
            throw new IllegalArgumentException("La fin doit être postérieure au début");
        }
        this.materiel = materiel;
        this.demandeur = demandeur;
        this.debut = debut;
        this.fin = fin;
        this.statut = StatutReservation.DEMANDEE;
        this.dateHeureDemande = LocalDateTime.now();
    }

    /** Deux périodes [debut, fin[ se chevauchent si chacune commence avant la fin de l'autre. */
    public boolean chevauche(Reservation autre) {
        return materiel.estLeMemeQue(autre.materiel)
                && debut.isBefore(autre.fin)
                && autre.debut.isBefore(fin);
    }

    /**
     * Confirme la réservation. Une entité ne peut pas interroger la base : le service lui passe
     * les réservations déjà confirmées du matériel (calculées par ReservationRepository).
     */
    public void confirmer(Collection<Reservation> confirmeesDuMateriel) {
        if (statut != StatutReservation.DEMANDEE) {
            throw new IllegalStateException("Seule une réservation demandée peut être confirmée");
        }
        if (!materiel.estDisponible()) {
            throw new IllegalStateException("Le matériel " + materiel.getNumeroInventaire()
                    + " n'est pas disponible (" + materiel.getEtat() + ")");
        }
        for (Reservation autre : confirmeesDuMateriel) {
            if (autre != this && autre.statut == StatutReservation.CONFIRMEE && chevauche(autre)) {
                throw new IllegalStateException("Chevauchement avec une réservation confirmée du "
                        + autre.debut + " au " + autre.fin);
            }
        }
        statut = StatutReservation.CONFIRMEE;
    }

    public void annuler() {
        if (statut == StatutReservation.ANNULEE) {
            throw new IllegalStateException("La réservation est déjà annulée");
        }
                if (!bons.isEmpty()) {
            throw new IllegalStateException("Impossible d'annuler : un bon de travail y est rattaché");
        }
        statut = StatutReservation.ANNULEE;
        heuresHorsQuota = BigDecimal.ZERO;   // elle n'est plus décomptée du quota
    }

        public boolean estConfirmee() {
        return statut == StatutReservation.CONFIRMEE;
    }

    /** Appelée par QuotaAnnuel.imputer, qui vérifie les règles et garde les deux côtés à jour. */
    public void imputerSur(QuotaAnnuel nouveauQuota, BigDecimal heuresAuDela) {
        this.quota = nouveauQuota;
        this.heuresHorsQuota = heuresAuDela;
    }

    /** Appelée par BonDeTravail.rattacher pour garder les deux côtés à jour. */
    public void ajouterBon(BonDeTravail bon) {
        if (!bons.contains(bon)) {
            bons.add(bon);
        }
    }

    public BigDecimal dureeHeures() {
        long minutes = Duration.between(debut, fin).toMinutes();
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public Materiel getMateriel() {
        return materiel;
    }

    public Agriculteur getDemandeur() {
        return demandeur;
    }

    public LocalDateTime getDateHeureDemande() {
        return dateHeureDemande;
    }

    public LocalDateTime getDebut() {
        return debut;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    public StatutReservation getStatut() {
        return statut;
    }

    public BigDecimal getHeuresHorsQuota() {
        return heuresHorsQuota;
    }

    public QuotaAnnuel getQuota() {
        return quota;
    }
        
    public List<BonDeTravail> getBons() {
        return Collections.unmodifiableList(bons);
    }
}
