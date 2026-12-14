package fr.lns.agripartage.materiel;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Requêtes polymorphes : elles renvoient les automoteurs ET les outils attelés. */
public interface MaterielRepository extends JpaRepository<Materiel, Long> {

    List<Materiel> findByEtat(EtatMateriel etat);

    Optional<Materiel> findByNumeroInventaire(String numeroInventaire);

    boolean existsByNumeroInventaire(String numeroInventaire);
}