package fr.lns.agripartage.facture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.atelier.Intervention;
import fr.lns.agripartage.atelier.TypeIntervention;
import fr.lns.agripartage.bon.BonDeTravail;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.securite.Acces;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;

/** Rejoue l'essai Swagger de la fiche F10 : la facture d'août du GAEC (document E). */
@DataJpaTest
@Import({FactureService.class, Acces.class})
@WithMockUser(roles = "GESTION")
class FactureServiceTest {

    private static final YearMonth AOUT = YearMonth.of(2026, 8);
    private static final LocalDate EMISSION = LocalDate.of(2026, 9, 5);

    @Autowired
    private TestEntityManager em;

    @Autowired
    private FactureService service;

    private Exploitation gaec;
    private Exploitation earl;
    private Agriculteur jean;
    private Automoteur moi01;
    private Automoteur tel02;
    private Intervention casse;

    @BeforeEach
    void preparer() {
        gaec = em.persist(JeuDeDonnees.gaecDesTroisChenes());
        earl = em.persist(JeuDeDonnees.earlMazaud());
        jean = gaec.getRepresentant();
        moi01 = em.persist(JeuDeDonnees.moi01(em.persist(JeuDeDonnees.moissonneuse()), jean));
        tel02 = em.persist(JeuDeDonnees.tel02(em.persist(JeuDeDonnees.telescopique()), jean));

        em.persist(new BonDeTravail("0405", LocalDate.of(2026, 8, 12), tel02, jean,
                new BigDecimal("6"), "Bessines", new BigDecimal("1200.0"), new BigDecimal("1206.0")));
        BonDeTravail bon0412 = new BonDeTravail("0412", LocalDate.of(2026, 8, 14), moi01, jean,
                new BigDecimal("18.5"), "Coussac-Bonneval", new BigDecimal("2314.5"), new BigDecimal("2323.0"));
        bon0412.affecterChauffeur(em.persist(JeuDeDonnees.thomasBrousse()), new BigDecimal("8.5"));
        em.persist(bon0412);

        casse = new Intervention("A-2026-087", LocalDate.of(2026, 8, 16), TypeIntervention.REPARATION_CASSE,
                new BigDecimal("3.5"), "Courroie du batteur", moi01, em.persist(JeuDeDonnees.kevinFaure()), bon0412);
        casse.appliquerFranchise(new BigDecimal("150.00"));
        em.persist(casse);
    }

    private void bonDeLEarl(String numero, LocalDate date) {
        em.persist(new BonDeTravail(numero, date, tel02, earl.getRepresentant(),
                new BigDecimal("4"), "Bessines", new BigDecimal("1200.0"), new BigDecimal("1204.0")));
    }

    @Test
    void la_facture_d_aout_du_gaec_vaut_3725_40_ttc() {
        List<FactureDto> creees = service.generer(AOUT, EMISSION);

        assertThat(creees).hasSize(1);
        FactureDto f = creees.get(0);
        assertThat(f.numero()).isEqualTo("2026-0001");
        assertThat(f.exploitation()).isEqualTo("GAEC des Trois Chênes");
        assertThat(f.mois()).isEqualTo("2026-08");
        assertThat(f.totalHT()).isEqualByComparingTo("3104.50");
        assertThat(f.tva()).isEqualByComparingTo("620.90");
        assertThat(f.totalTTC()).isEqualByComparingTo("3725.40");
        assertThat(f.echeance()).isEqualTo(LocalDate.of(2026, 10, 5));
        assertThat(f.statut()).isEqualTo(StatutFacture.EMISE);
        assertThat(casse.estRefacturee()).isTrue();
    }

    @Test
    void generer_deux_fois_le_meme_mois_ne_refacture_rien() {
        service.generer(AOUT, EMISSION);
        assertThat(service.generer(AOUT, EMISSION)).isEmpty();
        assertThat(service.lister(null, null)).hasSize(1);
    }

    @Test
    void le_numero_continue_apres_le_dernier_de_l_annee() {
        em.persist(new Facture("2026-0213", LocalDate.of(2026, 8, 5), gaec, YearMonth.of(2026, 7)));
        assertThat(service.generer(AOUT, EMISSION)).extracting(FactureDto::numero).containsExactly("2026-0214");
    }

    @Test
    void une_facture_par_exploitation_avec_des_numeros_qui_se_suivent() {
        bonDeLEarl("0430", LocalDate.of(2026, 8, 20));

        List<FactureDto> creees = service.generer(AOUT, EMISSION);

        assertThat(creees).extracting(FactureDto::numero).containsExactly("2026-0001", "2026-0002");
        assertThat(creees).extracting(FactureDto::exploitation)
                .containsExactly("GAEC des Trois Chênes", gaecOuEarl());
        // 4 h × 23,00 € = 92,00 € HT, 18,40 € de TVA
        assertThat(creees.get(1).totalHT()).isEqualByComparingTo("92.00");
        assertThat(creees.get(1).totalTTC()).isEqualByComparingTo("110.40");
    }

    private String gaecOuEarl() {
        return earl.getRaisonSociale();
    }

    @Test
    void seuls_les_bons_du_mois_demande_sont_factures() {
        bonDeLEarl("0440", LocalDate.of(2026, 9, 2));   // un bon de septembre

        assertThat(service.generer(AOUT, EMISSION)).hasSize(1);   // le GAEC seulement

        List<FactureDto> septembre = service.generer(YearMonth.of(2026, 9), LocalDate.of(2026, 10, 5));
        assertThat(septembre).hasSize(1);
        assertThat(septembre.get(0).exploitation()).isEqualTo(earl.getRaisonSociale());
        assertThat(septembre.get(0).numero()).isEqualTo("2026-0002");
    }

    @Test
    void sans_bon_a_facturer_rien_n_est_cree() {
        assertThat(service.generer(YearMonth.of(2026, 3), EMISSION)).isEmpty();
    }

    @Test
    void le_detail_donne_les_lignes_le_representant_et_les_totaux() {
        service.generer(AOUT, EMISSION);

        FactureDetail detail = service.detail("2026-0001");

        assertThat(detail.representant()).isEqualTo(jean.nomComplet());
        assertThat(detail.lignes()).extracting(LigneFacture::type)
                .containsExactly("BON", "BON", "CHAUFFEUR", "FRANCHISE");
        assertThat(detail.lignes()).extracting(LigneFacture::montantHT).usingElementComparator(
                java.math.BigDecimal::compareTo).containsExactly(
                new BigDecimal("138.00"), new BigDecimal("2553.00"), new BigDecimal("263.50"),
                new BigDecimal("150.00"));
        assertThat(detail.lignes().get(2).designation()).isEqualTo("Chauffeur T. Brousse");
        assertThat(detail.totalTTC()).isEqualByComparingTo("3725.40");
    }

    @Test
    void payer_une_facture_puis_refuser_de_la_payer_deux_fois() {
        service.generer(AOUT, EMISSION);

        assertThat(service.payer("2026-0001").statut()).isEqualTo(StatutFacture.PAYEE);
        assertThatThrownBy(() -> service.payer("2026-0001"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("déjà payée");
    }

    @Test
    void les_factures_dont_l_echeance_est_depassee_passent_en_retard() {
        service.generer(AOUT, EMISSION);   // échéance le 05/10/2026

        assertThat(service.marquerLesRetards(LocalDate.of(2026, 10, 5))).isZero();
        assertThat(service.marquerLesRetards(LocalDate.of(2026, 10, 6))).isEqualTo(1);
        assertThat(service.detail("2026-0001").statut()).isEqualTo(StatutFacture.EN_RETARD);
        // une facture en retard peut encore être payée
        assertThat(service.payer("2026-0001").statut()).isEqualTo(StatutFacture.PAYEE);
    }

    @Test
    void lister_avec_filtres() {
        bonDeLEarl("0430", LocalDate.of(2026, 8, 20));
        service.generer(AOUT, EMISSION);
        service.payer("2026-0002");

        assertThat(service.lister(null, null)).hasSize(2);
        assertThat(service.lister(gaec.getId(), null)).extracting(FactureDto::numero).containsExactly("2026-0001");
        assertThat(service.lister(null, StatutFacture.PAYEE)).extracting(FactureDto::numero)
                .containsExactly("2026-0002");
    }

    @Test
    void une_facture_inconnue_donne_404() {
        assertThatThrownBy(() -> service.detail("2026-9999")).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.payer("2026-9999")).isInstanceOf(RessourceIntrouvableException.class);
    }
}
