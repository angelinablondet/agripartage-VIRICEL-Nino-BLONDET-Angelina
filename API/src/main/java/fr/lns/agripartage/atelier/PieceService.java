package fr.lns.agripartage.atelier;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PieceService {

    private final PieceRepository pieces;

    public PieceService(PieceRepository pieces) {
        this.pieces = pieces;
    }

    @Transactional(readOnly = true)
    public List<PieceDto> lister() {
        return pieces.findAllByOrderByReferenceFournisseurAsc().stream().map(PieceDto::depuis).toList();
    }

    public PieceDto creer(PieceCreation demande) {
        if (pieces.existsByReferenceFournisseur(demande.referenceFournisseur())) {
            throw new IllegalStateException("La référence " + demande.referenceFournisseur() + " existe déjà");
        }
        Piece piece = new Piece(demande.referenceFournisseur(), demande.libelle(), demande.prixUnitaire(),
                demande.quantiteStock());
        return PieceDto.depuis(pieces.save(piece));
    }

    public PieceDto reapprovisionner(Long id, int quantite) {
        Piece piece = pieces.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Pièce", id));
        piece.reapprovisionner(quantite);   // entité managée : enregistrée en fin de transaction
        return PieceDto.depuis(piece);
    }
}
