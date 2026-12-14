package fr.lns.agripartage.quota;

import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.exploitation.Exploitation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

/**
 * Volume d'heures qu'une exploitation prévoit d'utiliser pour une catégorie de matériel une année donnée.
 * <p>
 * Le décompte des réservations confirmées (heures consommées, heures hors quota) est ajouté avec F06.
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

    public Long getId() { return id; }
    public Exploitation getExploitation() { return exploitation; }
    public Categorie getCategorie() { return categorie; }
    public int getAnnee() { return annee; }
    public BigDecimal getHeuresPrevues() { return heuresPrevues; }
}
