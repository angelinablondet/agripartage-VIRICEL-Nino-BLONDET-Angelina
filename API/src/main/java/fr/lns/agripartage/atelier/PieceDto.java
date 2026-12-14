package fr.lns.agripartage.atelier;

import java.math.BigDecimal;

public record PieceDto(Long id, String referenceFournisseur, String libelle, BigDecimal prixUnitaire,
                       int quantiteStock) {

    public static PieceDto depuis(Piece p) {
        return new PieceDto(p.getId(), p.getReferenceFournisseur(), p.getLibelle(), p.getPrixUnitaire(),
                p.getQuantiteStock());
    }
}
