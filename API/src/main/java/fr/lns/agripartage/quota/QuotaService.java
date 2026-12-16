package fr.lns.agripartage.quota;

import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.categorie.CategorieRepository;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.exploitation.ExploitationRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class QuotaService {

    private final QuotaAnnuelRepository quotas;
    private final ExploitationRepository exploitations;
    private final CategorieRepository categories;

    public QuotaService(QuotaAnnuelRepository quotas, ExploitationRepository exploitations,
                        CategorieRepository categories) {
        this.quotas = quotas;
        this.exploitations = exploitations;
        this.categories = categories;
    }

    /** Quotas d'une exploitation, pour une année ou (annee = null) pour toutes. */
    @Transactional(readOnly = true)
    public List<QuotaDto> lister(Long exploitationId, Integer annee) {
        if (!exploitations.existsById(exploitationId)) {
            throw new RessourceIntrouvableException("Exploitation", exploitationId);
        }
        List<QuotaAnnuel> trouves = annee == null
                ? quotas.findByExploitationIdOrderByAnneeAscCategorieLibelleAsc(exploitationId)
                : quotas.findByExploitationIdAndAnneeOrderByCategorieLibelleAsc(exploitationId, annee);
        return trouves.stream().map(QuotaDto::depuis).toList();   // conversion DANS la transaction
    }

    /** Quotas dépassés d'une année, toutes exploitations confondues. */
    @Transactional(readOnly = true)
    public List<QuotaDto> depasses(int annee) {
        return quotas.findByAnneeOrderByExploitationRaisonSocialeAscCategorieLibelleAsc(annee).stream()
                .filter(QuotaAnnuel::estDepasse)
                .map(QuotaDto::depuis).toList();
    }

    public QuotaDto definir(Long exploitationId, QuotaCreation demande) {
        Exploitation exploitation = exploitations.findById(exploitationId)
                .orElseThrow(() -> new RessourceIntrouvableException("Exploitation", exploitationId));
        Categorie categorie = categories.findById(demande.categorieId())
                .orElseThrow(() -> new RessourceIntrouvableException("Catégorie", demande.categorieId()));
        // Les règles (doublon, année d'adhésion, heures > 0) sont dans l'entité.
        QuotaAnnuel quota = exploitation.definirQuota(categorie, demande.annee(), demande.heuresPrevues());
        return QuotaDto.depuis(quotas.save(quota));   // save pour obtenir l'id tout de suite
    }
}
