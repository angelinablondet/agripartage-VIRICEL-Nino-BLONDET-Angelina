package fr.lns.agripartage.atelier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.bon.BonDeTravail;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.materiel.OutilAttele;
import fr.lns.agripartage.salarie.Salarie;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Réparation après casse : bon d'origine et franchise (F10). */
class InterventionCasseTest {

    private Automoteur moi01;
    private OutilAttele cha01;
    private Salarie kevin;
    private BonDeTravail bon0412;

    @BeforeEach
    void preparer() {
        var jean = JeuDeDonnees.gaecDesTroisChenes().getRepresentant();
        moi01 = JeuDeDonnees.moi01(JeuDeDonnees.moissonneuse(), jean);
        cha01 = JeuDeDonnees.cha01(JeuDeDonnees.charrue(), jean);
        kevin = JeuDeDonnees.kevinFaure();
        bon0412 = new BonDeTravail("0412", LocalDate.of(2026, 8, 14), moi01, jean,
                new BigDecimal("18.5"), "Coussac-Bonneval", new BigDecimal("2314.5"), new BigDecimal("2323.0"));
    }

    private Intervention casse() {
        return new Intervention("A-2026-087", LocalDate.of(2026, 8, 16), TypeIntervention.REPARATION_CASSE,
                new BigDecimal("3.5"), "Courroie du batteur", moi01, kevin, bon0412);
    }

    @Test
    void une_casse_garde_son_bon_d_origine() {
        Intervention casse = casse();
        assertThat(casse.getBonOrigine()).isSameAs(bon0412);
        assertThat(casse.getMontantFranchise()).isNull();
        assertThat(casse.estRefacturee()).isFalse();
    }

    @Test
    void une_casse_sans_bon_d_origine_est_refusee() {
        assertThatThrownBy(() -> new Intervention("A-2026-087", LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), "Courroie", moi01, kevin))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("bon de travail d'origine");
    }

    @Test
    void un_bon_d_origine_est_interdit_pour_une_autre_intervention() {
        assertThatThrownBy(() -> new Intervention("A-2026-088", LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_PANNE, new BigDecimal("2"), "Panne", moi01, kevin, bon0412))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Seule une réparation après casse");
    }

    @Test
    void le_bon_d_origine_doit_porter_sur_le_meme_materiel() {
        assertThatThrownBy(() -> new Intervention("A-2026-087", LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), "Soc", cha01, kevin, bon0412))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("autre matériel");
    }

    @Test
    void appliquer_une_franchise() {
        Intervention casse = casse();
        casse.appliquerFranchise(new BigDecimal("150.00"));
        assertThat(casse.getMontantFranchise()).isEqualByComparingTo("150.00");
    }

    @Test
    void la_franchise_doit_etre_strictement_positive() {
        Intervention casse = casse();
        assertThatThrownBy(() -> casse.appliquerFranchise(BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> casse.appliquerFranchise(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void seule_une_casse_peut_avoir_une_franchise() {
        Intervention entretien = new Intervention("A-2026-090", LocalDate.of(2026, 8, 20),
                TypeIntervention.ENTRETIEN_PREVENTIF, new BigDecimal("1"), "Révision", moi01, kevin);
        assertThatThrownBy(() -> entretien.appliquerFranchise(new BigDecimal("10")))
                .isInstanceOf(IllegalStateException.class);
    }
}
