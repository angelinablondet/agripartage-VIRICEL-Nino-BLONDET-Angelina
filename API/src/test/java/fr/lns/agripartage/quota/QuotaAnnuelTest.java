package fr.lns.agripartage.quota;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.reservation.Reservation;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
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

    // ---- décompte des réservations confirmées ----

    private final Automoteur moi01 = JeuDeDonnees.moi01(moissonneuse, gaec.getRepresentant());

    private static Reservation confirmee(Materiel materiel, Agriculteur demandeur, LocalDateTime debut, int heures) {
        Reservation r = new Reservation(materiel, demandeur, debut, debut.plusHours(heures));
        r.confirmer(List.of());
        return r;
    }

    private Reservation duGaec(int jour, int heures) {
        return confirmee(moi01, gaec.getRepresentant(), LocalDateTime.of(2026, 8, jour, 7, 0), heures);
    }

    @Test
    void un_quota_sans_reservation_est_entier() {
        QuotaAnnuel quota = gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));

        assertThat(quota.heuresConsommees()).isEqualByComparingTo("0");
        assertThat(quota.heuresRestantes()).isEqualByComparingTo("20");
        assertThat(quota.estDepasse()).isFalse();
    }

    @Test
    void decompte_les_heures_jusqu_au_quota_exact_sans_depassement() {
        QuotaAnnuel quota = gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));
        Reservation premiere = duGaec(3, 12);
        Reservation seconde = duGaec(5, 8);
        quota.imputer(premiere);
        assertThat(quota.heuresRestantes()).isEqualByComparingTo("8");
        quota.imputer(seconde);

        assertThat(quota.heuresConsommees()).isEqualByComparingTo("20");
        assertThat(quota.heuresRestantes()).isEqualByComparingTo("0");
        assertThat(quota.estDepasse()).isFalse();
        assertThat(seconde.getHeuresHorsQuota()).isEqualByComparingTo("0");
        assertThat(seconde.getQuota()).isSameAs(quota);
    }

    @Test
    void trente_sept_heures_pour_vingt_prevues_font_dix_sept_heures_hors_quota() {
        QuotaAnnuel quota = gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));
        Reservation longue = duGaec(13, 37);
        Reservation suivante = duGaec(20, 6);
        quota.imputer(longue);
        quota.imputer(suivante);

        assertThat(longue.getHeuresHorsQuota()).isEqualByComparingTo("17");
        assertThat(suivante.getHeuresHorsQuota()).isEqualByComparingTo("6");   // tout est hors quota
        assertThat(quota.heuresConsommees()).isEqualByComparingTo("43");
        assertThat(quota.heuresRestantes()).isEqualByComparingTo("0");
        assertThat(quota.estDepasse()).isTrue();
    }

    @Test
    void une_reservation_annulee_rend_ses_heures() {
        QuotaAnnuel quota = gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));
        Reservation longue = duGaec(13, 37);
        quota.imputer(longue);
        longue.annuler();

        assertThat(quota.heuresConsommees()).isEqualByComparingTo("0");
        assertThat(quota.estDepasse()).isFalse();
        assertThat(longue.getHeuresHorsQuota()).isEqualByComparingTo("0");
    }

    @Test
    void refuse_une_reservation_seulement_demandee_ou_deja_decomptee() {
        QuotaAnnuel quota = gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));
        LocalDateTime debut = LocalDateTime.of(2026, 8, 13, 7, 0);
        Reservation demandee = new Reservation(moi01, gaec.getRepresentant(), debut, debut.plusHours(5));
        assertThatThrownBy(() -> quota.imputer(demandee))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("confirmée");

        Reservation confirmee = duGaec(20, 5);
        quota.imputer(confirmee);
        assertThatThrownBy(() -> quota.imputer(confirmee))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("déjà décomptée");
        assertThat(quota.heuresConsommees()).isEqualByComparingTo("5");
    }

    @Test
    void refuse_une_autre_exploitation_une_autre_categorie_ou_une_autre_annee() {
        QuotaAnnuel quota = gaec.definirQuota(moissonneuse, 2026, new BigDecimal("20"));
        Agriculteur jean = gaec.getRepresentant();
        LocalDateTime aout = LocalDateTime.of(2026, 8, 13, 7, 0);
        Reservation deLEarl = confirmee(moi01, JeuDeDonnees.earlMazaud().getRepresentant(), aout, 5);
        Reservation charrue = confirmee(JeuDeDonnees.cha01(JeuDeDonnees.charrue(), jean), jean, aout, 5);
        Reservation en2027 = confirmee(moi01, jean, aout.plusYears(1), 5);

        for (Reservation r : List.of(deLEarl, charrue, en2027)) {
            assertThatThrownBy(() -> quota.imputer(r)).isInstanceOf(IllegalArgumentException.class);
        }
        assertThat(quota.heuresConsommees()).isEqualByComparingTo("0");
    }
}
