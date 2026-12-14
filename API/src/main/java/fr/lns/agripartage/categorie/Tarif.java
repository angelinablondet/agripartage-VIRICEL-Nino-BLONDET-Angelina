package fr.lns.agripartage.categorie;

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

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"categorie_id", "annee"}))
public class Tarif {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "categorie_id", nullable = false)
    private Categorie categorie;

    @Column(nullable = false)
    private int annee;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prixUnitaireHT;

    /** Majoration en pourcentage appliquée aux heures hors quota (ex. 15.00 = 15 %). */
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal tauxMajoration;

    protected Tarif() {
    }

    // Visibilité paquetage : on crée un tarif uniquement via Categorie.ajouterTarif.
    Tarif(Categorie categorie, int annee, BigDecimal prixUnitaireHT, BigDecimal tauxMajoration) {
        if (prixUnitaireHT == null || prixUnitaireHT.signum() <= 0) {
            throw new IllegalArgumentException("Le prix unitaire doit être positif");
        }
        if (tauxMajoration == null || tauxMajoration.signum() < 0) {
            throw new IllegalArgumentException("Le taux de majoration ne peut pas être négatif");
        }
        this.categorie = categorie;
        this.annee = annee;
        this.prixUnitaireHT = prixUnitaireHT;
        this.tauxMajoration = tauxMajoration;
    }

    public Long getId() { return id; }
    public Categorie getCategorie() { return categorie; }
    public int getAnnee() { return annee; }
    public BigDecimal getPrixUnitaireHT() { return prixUnitaireHT; }
    public BigDecimal getTauxMajoration() { return tauxMajoration; }
}
