package fr.lns.agripartage.repository;

import fr.lns.agripartage.model.Categorie;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategorieRepository extends JpaRepository<Categorie, Long> {

    Optional<Categorie> findByLibelle(String libelle);

    boolean existsByLibelle(String libelle);
}
