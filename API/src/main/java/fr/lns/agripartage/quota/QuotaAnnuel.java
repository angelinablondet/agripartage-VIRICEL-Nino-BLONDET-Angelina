package fr.lns.agripartage.quota;

import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.reservation.Reservation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Volume d'heures qu'une exploitation prévoit d'utiliser pour une catégorie de matériel une année donnée.
 * <p>
 * Les heures consommées sont calculées à partir des réservations confirmées, jamais stockées.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_quota_exploitation_categorie_annee",
        columnNames = {"exploitation_id", "categorie_id", "annee"}))
public class QuotaAnnuel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "exploitation_id", nullable = false)
    private Exploitation exploitation;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "categorie_id", nullable = false)
    private Categorie categorie;

    @Column(nullable = false)
    private int annee;

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal heuresPrevues;

    // Côté « inverse » : c'est Reservation.quota qui écrit la clé étrangère.
    @OneToMany(mappedBy = "quota")
    private List<Reservation> reservations = new ArrayList<>();

    protected QuotaAnnuel() {
        // réservé à JPA
    }

    /** Ne pas appeler directement : passer par Exploitation.definirQuota (publique car Exploitation est dans un autre paquetage). */
    public QuotaAnnuel(Exploitation exploitation, Categorie categorie, int annee, BigDecimal heuresPrevues) {
        if (exploitation == null || categorie == null) {
            throw new IllegalArgumentException("L'exploitation et la catégorie sont obligatoires");
        }
        if (heuresPrevues == null || heuresPrevues.signum() <= 0) {
            throw new IllegalArgumentException("Le nombre d'heures prévues doit être positif");
        }
        this.exploitation = exploitation;
        this.categorie = categorie;
        this.annee = annee;
        this.heuresPrevues = heuresPrevues;
    }

    /** Vrai si ce quota porte sur cette catégorie et cette année. */
    public boolean concerne(Categorie autreCategorie, int autreAnnee) {
        if (annee != autreAnnee) {
            return false;
        }
        if (categorie == autreCategorie) {
            return true;
        }
        // Deux instances différentes peuvent représenter la même ligne en base : on compare alors les identifiants.
        return categorie.getId() != null && categorie.getId().equals(autreCategorie.getId());
    }

    /** Seules les réservations confirmées comptent : une réservation annulée rend ses heures. */
    public BigDecimal heuresConsommees() {
        return reservations.stream()
                .filter(Reservation::estConfirmee)
                .map(Reservation::dureeHeures)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal heuresRestantes() {
        return heuresPrevues.subtract(heuresConsommees()).max(BigDecimal.ZERO);
    }

    public boolean estDepasse() {
        return heuresConsommees().compareTo(heuresPrevues) > 0;
    }

    /** À appeler après la confirmation : rattache la réservation et calcule ses heures hors quota. */
    public void imputer(Reservation r) {
        if (!r.estConfirmee()) {
            throw new IllegalStateException("Seule une réservation confirmée est décomptée du quota");
        }
        if (r.getQuota() != null) {
            throw new IllegalStateException("La réservation est déjà décomptée d'un quota");
        }
        if (!estMonExploitation(r.getDemandeur().getExploitation())) {
            throw new IllegalArgumentException("La réservation n'appartient pas à cette exploitation");
        }
        if (!concerne(r.getMateriel().getCategorie(), r.getDebut().getYear())) {
            throw new IllegalArgumentException("Catégorie ou année différente de celle du quota");
        }
        reservations.add(r);
        BigDecimal depassement = heuresConsommees().subtract(heuresPrevues).max(BigDecimal.ZERO);
        // Au plus la durée de CETTE réservation : le dépassement précédent est déjà compté sur les autres.
        r.imputerSur(this, depassement.min(r.dureeHeures()));
    }

    /** Compare les identifiants si besoin : Hibernate peut renvoyer un proxy. */
    private boolean estMonExploitation(Exploitation autre) {
        return autre == exploitation
                || autre != null && autre.getId() != null && autre.getId().equals(exploitation.getId());
    }

    public Long getId() { return id; }
    public Exploitation getExploitation() { return exploitation; }
    public Categorie getCategorie() { return categorie; }
    public int getAnnee() { return annee; }
    public BigDecimal getHeuresPrevues() { return heuresPrevues; }
}
