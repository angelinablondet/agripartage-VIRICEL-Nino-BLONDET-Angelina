package fr.lns.agripartage.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.model.enums.Poste;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class SalarieTest {

    @Test
    void thomas_brousse_est_chauffeur_a_31_euros_de_l_heure() {
        Salarie thomas = JeuDeDonnees.thomasBrousse();
        assertThat(thomas.getTauxHoraire()).isEqualByComparingTo("31.00");
        assertThat(thomas.peutConduire()).isTrue();
    }

    @Test
    void un_mecanicien_d_atelier_ne_conduit_pas() {
        assertThat(JeuDeDonnees.kevinFaure().peutConduire()).isFalse();
    }

    @Test
    void refuse_un_matricule_mal_forme() {
        for (String matricule : new String[] {"2", "S2", "S023", "s02", "X02"}) {
            assertThatThrownBy(() -> new Salarie(matricule, "Brousse", "Thomas", LocalDate.of(2017, 4, 3),
                    Poste.CHAUFFEUR_MECANICIEN, new BigDecimal("31.00")))
                    .as("matricule %s", matricule)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("S02");
        }
    }

    @Test
    void refuse_un_taux_horaire_nul_ou_negatif() {
        assertThatThrownBy(() -> new Salarie("S04", "Martin", "Luc", LocalDate.of(2020, 1, 1),
                Poste.MECANICIEN_ATELIER, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        Salarie thomas = JeuDeDonnees.thomasBrousse();
        assertThatThrownBy(() -> thomas.modifierTauxHoraire(new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(thomas.getTauxHoraire()).isEqualByComparingTo("31.00");   // inchangé
    }

    @Test
    void refuse_une_date_d_embauche_dans_le_futur() {
        assertThatThrownBy(() -> new Salarie("S04", "Martin", "Luc", LocalDate.now().plusDays(1),
                Poste.MECANICIEN_ATELIER, new BigDecimal("29.00")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void modifier_le_taux_horaire() {
        Salarie thomas = JeuDeDonnees.thomasBrousse();
        thomas.modifierTauxHoraire(new BigDecimal("33.00"));
        assertThat(thomas.getTauxHoraire()).isEqualByComparingTo("33.00");
    }
}
