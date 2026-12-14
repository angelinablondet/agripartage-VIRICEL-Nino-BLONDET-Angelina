package fr.lns.agripartage.atelier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.salarie.Salarie;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class InterventionTest {

    private final Exploitation gaec = JeuDeDonnees.gaecDesTroisChenes();
    private final Automoteur moi01 = JeuDeDonnees.moi01(JeuDeDonnees.moissonneuse(), gaec.getRepresentant());
    private final Salarie kevin = JeuDeDonnees.kevinFaure();
    private final Piece courroie = JeuDeDonnees.courroie84455012();   // 186,40 €, 3 en stock
    private final Piece graisse = JeuDeDonnees.graisseGR400();        // 9,80 €, 20 en stock

    private Intervention reparation(String numero, LocalDate date) {
        return new Intervention(numero, date, TypeIntervention.REPARATION_PANNE, new BigDecimal("3.5"),
                "Remplacement de la courroie d'entraînement du batteur, graissage des paliers", moi01, kevin);
    }

    @Test
    void cout_des_pieces_de_la_fiche_A_2026_087() {
        Intervention fiche = reparation("A-2026-087", LocalDate.of(2026, 8, 16));

        fiche.utiliserPiece(courroie, 1);
        fiche.utiliserPiece(graisse, 2);

        assertThat(fiche.coutPieces()).isEqualByComparingTo("206.00");   // 186,40 + 2 × 9,80
        assertThat(courroie.getQuantiteStock()).isEqualTo(2);            // stock décrémenté
        assertThat(graisse.getQuantiteStock()).isEqualTo(18);
    }

    @Test
    void la_meme_piece_utilisee_deux_fois_est_cumulee_sur_une_seule_ligne() {
        Intervention fiche = reparation("A-2026-087", LocalDate.of(2026, 8, 16));

        fiche.utiliserPiece(graisse, 1);
        fiche.utiliserPiece(graisse, 1);

        assertThat(fiche.getPiecesUtilisees()).singleElement()
                .satisfies(ligne -> assertThat(ligne.getQuantite()).isEqualTo(2));
        assertThat(fiche.coutPieces()).isEqualByComparingTo("19.60");
    }

    @Test
    void le_cout_d_entretien_additionne_les_interventions_de_l_annee() {
        reparation("A-2026-087", LocalDate.of(2026, 8, 16)).utiliserPiece(courroie, 1);   // 186,40
        new Intervention("A-2026-090", LocalDate.of(2026, 11, 3), TypeIntervention.ENTRETIEN_PREVENTIF,
                BigDecimal.ONE, "Révision d'hiver", moi01, kevin).utiliserPiece(graisse, 2);  // 19,60
        new Intervention("A-2025-140", LocalDate.of(2025, 12, 1), TypeIntervention.ENTRETIEN_PREVENTIF,
                BigDecimal.ONE, "Révision", moi01, kevin).utiliserPiece(graisse, 5);          // autre année

        assertThat(moi01.coutEntretien(2026)).isEqualByComparingTo("206.00");
        assertThat(moi01.coutEntretien(2025)).isEqualByComparingTo("49.00");
    }

    @Test
    void sans_intervention_le_cout_d_entretien_vaut_zero() {
        assertThat(moi01.coutEntretien(2025)).isEqualByComparingTo("0");
    }

    @Test
    void refuse_si_le_stock_est_insuffisant_sans_rien_modifier() {
        Intervention fiche = reparation("A-2026-087", LocalDate.of(2026, 8, 16));

        assertThatThrownBy(() -> fiche.utiliserPiece(courroie, 4))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Stock insuffisant");
        assertThat(courroie.getQuantiteStock()).isEqualTo(3);
        assertThat(fiche.getPiecesUtilisees()).isEmpty();
    }

    @Test
    void refuse_une_quantite_nulle() {
        Intervention fiche = reparation("A-2026-087", LocalDate.of(2026, 8, 16));
        assertThatThrownBy(() -> fiche.utiliserPiece(graisse, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refuse_une_duree_nulle() {
        assertThatThrownBy(() -> new Intervention("A-2026-091", LocalDate.of(2026, 9, 1),
                TypeIntervention.ENTRETIEN_PREVENTIF, BigDecimal.ZERO, "Révision", moi01, kevin))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void une_casse_est_refusee_tant_que_les_bons_de_travail_n_existent_pas() {
        assertThatThrownBy(() -> new Intervention("A-2026-087", LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), "Courroie", moi01, kevin))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("bon de travail d'origine");
    }
}
