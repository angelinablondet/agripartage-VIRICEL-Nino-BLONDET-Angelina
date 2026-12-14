package fr.lns.agripartage.atelier;

import java.math.BigDecimal;

public record PieceUtiliseeDto(Long pieceId, String referenceFournisseur, String libelle, int quantite,
                               BigDecimal prixUnitaire, BigDecimal cout) {

    public static PieceUtiliseeDto depuis(PieceUtilisee pu) {
        Piece p = pu.getPiece();
        return new PieceUtiliseeDto(p.getId(), p.getReferenceFournisseur(), p.getLibelle(), pu.getQuantite(),
                p.getPrixUnitaire(), pu.cout());
    }
}
