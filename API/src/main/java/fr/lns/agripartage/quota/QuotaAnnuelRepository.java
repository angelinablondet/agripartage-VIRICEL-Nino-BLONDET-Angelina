package fr.lns.agripartage.quota;

import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.exploitation.Exploitation;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface QuotaAnnuelRepository extends JpaRepository<QuotaAnnuel, Long> {

    /** Tous les quotas d'une exploitation, du plus ancien au plus récent. */
    List<QuotaAnnuel> findByExploitationIdOrderByAnneeAscCategorieLibelleAsc(Long exploitationId);

    /** Les quotas d'une exploitation pour une année, par libellé de catégorie. */
    List<QuotaAnnuel> findByExploitationIdAndAnneeOrderByCategorieLibelleAsc(Long exploitationId, int annee);

    /** Tous les quotas d'une année, par exploitation puis catégorie (suivi de la trésorière). */
    List<QuotaAnnuel> findByAnneeOrderByExploitationRaisonSocialeAscCategorieLibelleAsc(int annee);

    /**
     * Quota à décompter, verrouillé (SELECT ... FOR UPDATE) : deux réservations confirmées en même temps
     * sur deux matériels de la même catégorie passent l'une après l'autre.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<QuotaAnnuel> findByExploitationAndCategorieAndAnnee(Exploitation exploitation, Categorie categorie,
                                                                 int annee);
}
