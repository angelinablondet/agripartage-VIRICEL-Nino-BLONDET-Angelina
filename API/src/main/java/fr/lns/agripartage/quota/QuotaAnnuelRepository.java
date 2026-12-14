package fr.lns.agripartage.quota;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuotaAnnuelRepository extends JpaRepository<QuotaAnnuel, Long> {

    /** Tous les quotas d'une exploitation, du plus ancien au plus récent. */
    List<QuotaAnnuel> findByExploitationIdOrderByAnneeAscCategorieLibelleAsc(Long exploitationId);

    /** Les quotas d'une exploitation pour une année, par libellé de catégorie. */
    List<QuotaAnnuel> findByExploitationIdAndAnneeOrderByCategorieLibelleAsc(Long exploitationId, int annee);
}
