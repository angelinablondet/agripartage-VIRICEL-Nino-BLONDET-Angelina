package fr.lns.agripartage.materiel;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Requêtes polymorphes : elles renvoient les automoteurs ET les outils attelés. */
public interface MaterielRepository extends JpaRepository<Materiel, Long> {

    List<Materiel> findByEtat(EtatMateriel etat);

    Optional<Materiel> findByNumeroInventaire(String numeroInventaire);

    boolean existsByNumeroInventaire(String numeroInventaire);

     /** SELECT ... FOR UPDATE : une seule confirmation à la fois sur ce matériel (F06). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Materiel m where m.id = :id")
    Optional<Materiel> findByIdPourMiseAJour(@Param("id") Long id);

}