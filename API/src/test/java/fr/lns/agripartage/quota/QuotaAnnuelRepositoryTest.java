package fr.lns.agripartage.quota;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.exploitation.Exploitation;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
class QuotaAnnuelRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private QuotaAnnuelRepository quotas;

    private Exploitation gaec;
    private Categorie moissonneuse;
    private Categorie telescopique;

    @BeforeEach
    void enregistrer_les_donnees() {
        moissonneuse = em.persist(JeuDeDonnees.moissonneuse());
        telescopique = em.persist(JeuDeDonnees.telescopique());
        gaec = em.persist(JeuDeDonnees.gaecDesTroisChenes());
    }

    @Test
    void le_quota_est_enregistre_par_cascade_depuis_l_exploitation() {
        gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));
        em.flush();
        em.clear();   // la relecture vient vraiment de la base

        Exploitation relue = em.find(Exploitation.class, gaec.getId());
        assertThat(relue.getQuotas()).singleElement().satisfies(q -> {
            assertThat(q.getId()).isNotNull();
            assertThat(q.getCategorie().getLibelle()).isEqualTo("Moissonneuse");
            assertThat(q.getHeuresPrevues()).isEqualByComparingTo("20.00");
        });
    }

    @Test
    void filtre_par_annee_et_trie_par_categorie() {
        gaec.definirQuota(telescopique, 2026, new BigDecimal("40"));
        gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));
        gaec.definirQuota(moissonneuse, 2025, new BigDecimal("18"));
        em.flush();

        assertThat(quotas.findByExploitationIdAndAnneeOrderByCategorieLibelleAsc(gaec.getId(), 2026))
                .extracting(q -> q.getCategorie().getLibelle())
                .containsExactly("Moissonneuse", "Télescopique");
        assertThat(quotas.findByExploitationIdOrderByAnneeAscCategorieLibelleAsc(gaec.getId()))
                .extracting(QuotaAnnuel::getAnnee)
                .containsExactly(2025, 2026, 2026);
    }

    @Test
    void la_base_refuse_deux_quotas_pour_la_meme_exploitation_categorie_et_annee() {
        gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));
        em.flush();
        // On contourne volontairement l'entité : c'est la contrainte unique sur trois colonnes qui doit bloquer.
        assertThatThrownBy(() -> em.getEntityManager()
                .createNativeQuery("insert into quota_annuel (exploitation_id, categorie_id, annee, heures_prevues) "
                        + "values (?1, ?2, 2026, 30)")
                .setParameter(1, gaec.getId())
                .setParameter(2, moissonneuse.getId())
                .executeUpdate())
                .hasRootCauseInstanceOf(java.sql.SQLIntegrityConstraintViolationException.class);
    }
}
