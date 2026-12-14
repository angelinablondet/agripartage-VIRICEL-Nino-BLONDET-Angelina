package fr.lns.agripartage.atelier;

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

/** Classe d'association : porte l'attribut « quantite » du lien Intervention — Piece. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_piece_utilisee_intervention_piece", columnNames = {"intervention_id", "piece_id"}))
public class PieceUtilisee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "intervention_id", nullable = false)
    private Intervention intervention;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "piece_id", nullable = false)
    private Piece piece;

    @Column(nullable = false)
    private int quantite;

    protected PieceUtilisee() {
        // réservé à JPA
    }

    /** Créée uniquement par Intervention.utiliserPiece. */
    PieceUtilisee(Intervention intervention, Piece piece) {
        this.intervention = intervention;
        this.piece = piece;
    }

    void ajouter(int quantite) {
        this.quantite += quantite;
    }

    /** Quantité × prix unitaire de la pièce. */
    public BigDecimal cout() {
        return piece.getPrixUnitaire().multiply(BigDecimal.valueOf(quantite));
    }

    boolean concerne(Piece autre) {
        return piece == autre || (piece.getId() != null && piece.getId().equals(autre.getId()));
    }

    public Long getId() { return id; }
    public Intervention getIntervention() { return intervention; }
    public Piece getPiece() { return piece; }
    public int getQuantite() { return quantite; }
}
