package fr.lns.agripartage.atelier;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PieceRepository extends JpaRepository<Piece, Long> {

    boolean existsByReferenceFournisseur(String referenceFournisseur);

    List<Piece> findAllByOrderByReferenceFournisseurAsc();
}
