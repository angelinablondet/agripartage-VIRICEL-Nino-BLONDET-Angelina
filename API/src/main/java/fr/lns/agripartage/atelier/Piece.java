package fr.lns.agripartage.atelier;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;

/** Pièce détachée du magasin de l'atelier (filtre, courroie, dent de herse…). */
@Entity
public class Piece {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String referenceFournisseur;

    @Column(nullable = false, length = 100)
    private String libelle;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prixUnitaire;

    @Column(nullable = false)
    private int quantiteStock;

    protected Piece() {
        // réservé à JPA
    }

    public Piece(String referenceFournisseur, String libelle, BigDecimal prixUnitaire, int quantiteStock) {
        if (referenceFournisseur == null || referenceFournisseur.isBlank()) {
            throw new IllegalArgumentException("La référence fournisseur est obligatoire");
        }
        if (prixUnitaire == null || prixUnitaire.signum() < 0) {
            throw new IllegalArgumentException("Le prix unitaire ne peut pas être négatif");
        }
        if (quantiteStock < 0) {
            throw new IllegalArgumentException("Le stock ne peut pas être négatif");
        }
        this.referenceFournisseur = referenceFournisseur;
        this.libelle = libelle;
        this.prixUnitaire = prixUnitaire;
        this.quantiteStock = quantiteStock;
    }

    /** Appelée par Intervention.utiliserPiece (même paquetage) : le stock ne devient jamais négatif. */
    void retirerDuStock(int quantite) {
        if (quantite > quantiteStock) {
            throw new IllegalStateException("Stock insuffisant pour " + referenceFournisseur
                    + " : " + quantiteStock + " en stock, " + quantite + " demandé(s)");
        }
        quantiteStock -= quantite;
    }

    public void reapprovisionner(int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité doit être positive");
        }
        quantiteStock += quantite;
    }

    public Long getId() { return id; }
    public String getReferenceFournisseur() { return referenceFournisseur; }
    public String getLibelle() { return libelle; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public int getQuantiteStock() { return quantiteStock; }
}
