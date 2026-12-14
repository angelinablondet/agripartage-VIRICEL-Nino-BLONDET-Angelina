package fr.lns.agripartage.quota;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.exploitation.Exploitation;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class QuotaAnnuelTest {

    private final Exploitation gaec = JeuDeDonnees.gaecDesTroisChenes();   // adhérent depuis 2015
    private final Categorie moissonneuse = JeuDeDonnees.moissonneuse();

    @Test
    void l_exploitation_definit_un_quota() {
        QuotaAnnuel quota = gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));

        assertThat(quota.getExploitation()).isSameAs(gaec);
        assertThat(quota.getCategorie()).isSameAs(moissonneuse);
        assertThat(quota.getAnnee()).isEqualTo(2026);
        assertThat(quota.getHeuresPrevues()).isEqualByComparingTo("20");
        assertThat(gaec.getQuotas()).containsExactly(quota);
    }

    @Test
    void refuse_un_quota_en_double_pour_la_meme_categorie_et_la_meme_annee() {
        gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));

        assertThatThrownBy(() -> gaec.definirQuota(moissonneuse, 2026, new BigDecimal("30")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("existe déjà");
    }

    @Test
    void accepte_la_meme_categorie_une_autre_annee_et_une_autre_categorie_la_meme_annee() {
        gaec.definirQuota(moissonneuse, 2025, new BigDecimal("18"));
        gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));
        gaec.definirQuota(JeuDeDonnees.telescopique(), 2026, new BigDecimal("40"));

        assertThat(gaec.getQuotas()).hasSize(3);
    }

    @Test
    void refuse_une_annee_anterieure_a_l_adhesion() {
        assertThatThrownBy(() -> gaec.definirQuota(moissonneuse, 2014, new BigDecimal("20")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("antérieure à l'adhésion");
    }

    @Test
    void accepte_l_annee_de_l_adhesion() {
        assertThat(gaec.definirQuota(moissonneuse, 2015, new BigDecimal("20")).getAnnee()).isEqualTo(2015);
    }

    @Test
    void refuse_un_nombre_d_heures_nul_ou_negatif() {
        assertThatThrownBy(() -> gaec.definirQuota(moissonneuse, 2026, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> gaec.definirQuota(moissonneuse, 2026, new BigDecimal("-5")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(gaec.getQuotas()).isEmpty();
    }

    @Test
    void la_liste_des_quotas_n_est_pas_modifiable_de_l_exterieur() {
        assertThatThrownBy(() -> gaec.getQuotas().add(null))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
