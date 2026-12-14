package fr.lns.agripartage.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.model.enums.UniteFacturation;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CategorieTest {

    private final Categorie moissonneuse = JeuDeDonnees.moissonneuse();

    @Test
    void renvoie_le_tarif_de_l_annee_demandee() {
        assertThat(moissonneuse.tarifPour(2026).getPrixUnitaireHT()).isEqualByComparingTo("138.00");
        assertThat(moissonneuse.tarifPour(2025).getPrixUnitaireHT()).isEqualByComparingTo("132.00");
    }

    @Test
    void erreur_si_l_annee_n_est_pas_tarifee() {
        assertThatThrownBy(() -> moissonneuse.tarifPour(2027))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("2027");
    }

    @Test
    void refuse_un_second_tarif_pour_la_meme_annee() {
        assertThatThrownBy(() -> moissonneuse.ajouterTarif(2026, new BigDecimal("140.00"), BigDecimal.ZERO))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void refuse_un_prix_negatif_ou_nul() {
        Categorie semoir = new Categorie("Semoir à céréales", UniteFacturation.HECTARE);
        assertThatThrownBy(() -> semoir.ajouterTarif(2026, new BigDecimal("-1.00"), BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> semoir.ajouterTarif(2026, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refuse_un_taux_de_majoration_negatif() {
        Categorie semoir = new Categorie("Semoir à céréales", UniteFacturation.HECTARE);
        assertThatThrownBy(() -> semoir.ajouterTarif(2026, new BigDecimal("15.00"), new BigDecimal("-5")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void le_semoir_garde_le_meme_prix_mais_a_deux_lignes_de_tarif() {
        // Document A : 15,00 € en 2025 ET en 2026 → deux tarifs distincts.
        Categorie semoir = new Categorie("Semoir à céréales", UniteFacturation.HECTARE);
        semoir.ajouterTarif(2025, new BigDecimal("15.00"), BigDecimal.ZERO);
        semoir.ajouterTarif(2026, new BigDecimal("15.00"), BigDecimal.ZERO);
        assertThat(semoir.getTarifs()).hasSize(2);
        assertThat(semoir.tarifPour(2026).getPrixUnitaireHT()).isEqualByComparingTo("15.00");
    }
}
