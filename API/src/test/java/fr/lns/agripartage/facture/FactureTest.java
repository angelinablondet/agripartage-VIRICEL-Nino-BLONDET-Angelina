package fr.lns.agripartage.facture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.atelier.Intervention;
import fr.lns.agripartage.atelier.TypeIntervention;
import fr.lns.agripartage.bon.BonDeTravail;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.materiel.Automoteur;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Règles métier de F10 (sans Spring ni base) : le document E, l'arrondi, les refus, le paiement. */
class FactureTest {

    private Exploitation gaec;
    private Exploitation earl;
    private Agriculteur jean;
    private Automoteur moi01;
    private Automoteur tel02;

    @BeforeEach
    void preparer() {
        gaec = JeuDeDonnees.gaecDesTroisChenes();
        earl = JeuDeDonnees.earlMazaud();
        jean = gaec.getRepresentant();
        moi01 = JeuDeDonnees.moi01(JeuDeDonnees.moissonneuse(), jean);
        tel02 = JeuDeDonnees.tel02(JeuDeDonnees.telescopique(), jean);
    }

    private static BigDecimal d(String valeur) {
        return new BigDecimal(valeur);
    }

    private BonDeTravail bon0405() {
        return new BonDeTravail("0405", LocalDate.of(2026, 8, 12), tel02, jean,
                d("6"), "Bessines", d("1200.0"), d("1206.0"));
    }

    private BonDeTravail bon0412() {
        return new BonDeTravail("0412", LocalDate.of(2026, 8, 14), moi01, jean,
                d("18.5"), "Coussac-Bonneval", d("2314.5"), d("2323.0"));
    }

    private Facture factureAout() {
        return new Facture("2026-0214", LocalDate.of(2026, 9, 5), gaec, YearMonth.of(2026, 8));
    }

    // ---- le test exigé par le sujet : facture 2026-0214 (document E) ----

    @Test
    void facture_2026_0214_du_gaec_pour_aout() {
        BonDeTravail bon0405 = bon0405();
        BonDeTravail bon0412 = bon0412();
        bon0412.affecterChauffeur(JeuDeDonnees.thomasBrousse(), d("8.5"));
        Intervention casse = new Intervention("A-2026-087", LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_CASSE, d("3.5"), "Remplacement de la courroie du batteur",
                moi01, JeuDeDonnees.kevinFaure(), bon0412);
        casse.appliquerFranchise(d("150.00"));

        Facture facture = factureAout();
        facture.ajouterBon(bon0405);        // 6 h × 23,00 = 138,00
        facture.ajouterBon(bon0412);        // 2 553,00 + 263,50 = 2 816,50
        facture.ajouterFranchise(casse);    // 150,00

        assertThat(facture.totalHT()).isEqualByComparingTo("3104.50");
        assertThat(facture.tva()).isEqualByComparingTo("620.90");
        assertThat(facture.totalTTC()).isEqualByComparingTo("3725.40");
        assertThat(facture.dateEcheance()).isEqualTo(LocalDate.of(2026, 10, 5));
        assertThat(facture.getStatut()).isEqualTo(StatutFacture.EMISE);
        assertThat(facture.getMois()).isEqualTo(YearMonth.of(2026, 8));
        assertThat(facture.getMoisFacture()).isEqualTo(LocalDate.of(2026, 8, 1));
    }

    @Test
    void ajouter_un_bon_ou_une_franchise_les_marque_comme_factures() {
        BonDeTravail bon = bon0405();
        assertThat(bon.estFacture()).isFalse();
        factureAout().ajouterBon(bon);
        assertThat(bon.estFacture()).isTrue();
    }

    // ---- création ----

    @Test
    void refuse_un_numero_mal_forme() {
        assertThatThrownBy(() -> new Facture("2026-214", LocalDate.of(2026, 9, 5), gaec, YearMonth.of(2026, 8)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("AAAA-NNNN");
        assertThatThrownBy(() -> new Facture(null, LocalDate.of(2026, 9, 5), gaec, YearMonth.of(2026, 8)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Facture("2026-ABCD", LocalDate.of(2026, 9, 5), gaec, YearMonth.of(2026, 8)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void l_annee_du_numero_est_celle_de_l_emission() {
        assertThatThrownBy(() -> new Facture("2025-0214", LocalDate.of(2026, 9, 5), gaec, YearMonth.of(2026, 8)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("année");
    }

    @Test
    void une_facture_vide_vaut_zero() {
        Facture vide = factureAout();
        assertThat(vide.totalHT()).isEqualByComparingTo("0.00");
        assertThat(vide.totalTTC()).isEqualByComparingTo("0.00");
    }

    // ---- ajouterBon ----

    @Test
    void un_bon_n_est_facture_qu_une_seule_fois() {
        BonDeTravail bon = bon0405();
        factureAout().ajouterBon(bon);
        Facture doublon = new Facture("2026-0215", LocalDate.of(2026, 9, 5), gaec, YearMonth.of(2026, 8));
        assertThatThrownBy(() -> doublon.ajouterBon(bon))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("déjà facturé");
        assertThat(doublon.getBons()).isEmpty();
    }

    @Test
    void refuse_un_bon_de_l_earl_mazaud_sur_la_facture_du_gaec() {
        BonDeTravail bonEarl = new BonDeTravail("0430", LocalDate.of(2026, 8, 12), tel02,
                earl.getRepresentant(), d("4"), "Bessines", d("1200.0"), d("1204.0"));
        assertThatThrownBy(() -> factureAout().ajouterBon(bonEarl))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("autre exploitation");
        assertThat(bonEarl.estFacture()).isFalse();
    }

    @Test
    void refuse_un_bon_de_juillet_sur_la_facture_d_aout() {
        BonDeTravail bonJuillet = new BonDeTravail("0390", LocalDate.of(2026, 7, 31), tel02, jean,
                d("4"), "Bessines", d("1200.0"), d("1204.0"));
        assertThatThrownBy(() -> factureAout().ajouterBon(bonJuillet))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("mois facturé");
    }

    @Test
    void un_bon_de_2025_est_calcule_avec_le_tarif_2025() {
        BonDeTravail bon2025 = new BonDeTravail("0300", LocalDate.of(2025, 8, 14), moi01, jean,
                d("10"), "Bessines", d("2000.0"), d("2010.0"));
        Facture facture2025 = new Facture("2025-0100", LocalDate.of(2025, 9, 5), gaec, YearMonth.of(2025, 8));
        facture2025.ajouterBon(bon2025);

        assertThat(bon2025.montantHT()).isEqualByComparingTo("1320.00");   // 10 ha × 132,00 €
        assertThat(facture2025.totalHT()).isEqualByComparingTo("1320.00");
        assertThat(facture2025.tva()).isEqualByComparingTo("264.00");
        assertThat(facture2025.totalTTC()).isEqualByComparingTo("1584.00");
    }

    // ---- franchises ----

    private Intervention casseAvecFranchise(BonDeTravail bon, String montant) {
        Intervention casse = new Intervention("A-2026-087", LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_CASSE, d("3.5"), "Courroie", moi01,
                JeuDeDonnees.kevinFaure(), bon);
        if (montant != null) {
            casse.appliquerFranchise(d(montant));
        }
        return casse;
    }

    @Test
    void une_franchise_n_est_refacturee_qu_une_seule_fois() {
        Intervention casse = casseAvecFranchise(bon0412(), "150.00");
        factureAout().ajouterFranchise(casse);
        assertThat(casse.estRefacturee()).isTrue();
        Facture autre = new Facture("2026-0215", LocalDate.of(2026, 9, 5), gaec, YearMonth.of(2026, 8));
        assertThatThrownBy(() -> autre.ajouterFranchise(casse))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("déjà facturée");
    }

    @Test
    void refuse_une_casse_sans_franchise() {
        Intervention sansFranchise = casseAvecFranchise(bon0412(), null);
        assertThatThrownBy(() -> factureAout().ajouterFranchise(sansFranchise))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Aucune franchise");
    }

    @Test
    void refuse_la_franchise_d_une_casse_survenue_chez_une_autre_exploitation() {
        BonDeTravail bonEarl = new BonDeTravail("0430", LocalDate.of(2026, 8, 12), moi01,
                earl.getRepresentant(), d("4"), "Bessines", d("2314.5"), d("2318.0"));
        Intervention casseEarl = casseAvecFranchise(bonEarl, "150.00");
        assertThatThrownBy(() -> factureAout().ajouterFranchise(casseEarl))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("n'a pas eu lieu chez cette exploitation");
    }

    // ---- arrondi ----

    @Test
    void la_tva_est_arrondie_au_centime_superieur_a_0_005() {
        BonDeTravail bon = bon0412();
        Intervention casse = casseAvecFranchise(bon, "0.03");   // HT = 0,03 € : TVA 0,006 -> 0,01
        Facture f = factureAout();
        f.ajouterFranchise(casse);
        assertThat(f.totalHT()).isEqualByComparingTo("0.03");
        assertThat(f.tva()).isEqualByComparingTo("0.01");
        assertThat(f.totalTTC()).isEqualByComparingTo("0.04");   // HT + TVA arrondie, à 0,01 € près
    }

    // ---- paiement et retard ----

    @Test
    void marquer_payee_puis_refuser_de_payer_deux_fois() {
        Facture f = factureAout();
        f.marquerPayee();
        assertThat(f.getStatut()).isEqualTo(StatutFacture.PAYEE);
        assertThatThrownBy(f::marquerPayee)
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("déjà payée");
    }

    @Test
    void une_facture_n_est_en_retard_qu_apres_l_echeance() {
        Facture f = factureAout();   // émise le 05/09, échéance le 05/10
        f.marquerEnRetard(LocalDate.of(2026, 10, 5));   // le jour même : pas encore en retard
        assertThat(f.getStatut()).isEqualTo(StatutFacture.EMISE);
        f.marquerEnRetard(LocalDate.of(2026, 10, 6));
        assertThat(f.getStatut()).isEqualTo(StatutFacture.EN_RETARD);
    }

    @Test
    void une_facture_payee_ne_passe_pas_en_retard() {
        Facture f = factureAout();
        f.marquerPayee();
        f.marquerEnRetard(LocalDate.of(2027, 1, 1));
        assertThat(f.getStatut()).isEqualTo(StatutFacture.PAYEE);
    }

    @Test
    void une_facture_en_retard_peut_encore_etre_payee() {
        Facture f = factureAout();
        f.marquerEnRetard(LocalDate.of(2026, 11, 1));
        f.marquerPayee();
        assertThat(f.getStatut()).isEqualTo(StatutFacture.PAYEE);
    }

    @Test
    void les_listes_de_bons_et_de_franchises_ne_sont_pas_modifiables() {
        Facture f = factureAout();
        assertThatThrownBy(() -> f.getBons().add(bon0405())).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> f.getFranchises().clear()).isInstanceOf(UnsupportedOperationException.class);
    }
}
