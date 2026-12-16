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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class FactureRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private FactureRepository factures;

    private Exploitation gaec;
    private Exploitation earl;
    private Agriculteur jean;
    private Automoteur moi01;

    @BeforeEach
    void preparer() {
        gaec = em.persist(JeuDeDonnees.gaecDesTroisChenes());
        earl = em.persist(JeuDeDonnees.earlMazaud());
        jean = gaec.getRepresentant();
        moi01 = em.persist(JeuDeDonnees.moi01(em.persist(JeuDeDonnees.moissonneuse()), jean));
    }

    private Facture facture(String numero, Exploitation exploitation) {
        return new Facture(numero, LocalDate.of(2026, 9, 5), exploitation, YearMonth.of(2026, 8));
    }

    @Test
    void enregistre_puis_relit_une_facture_avec_son_bon_et_sa_franchise() {
        BonDeTravail bon = em.persist(new BonDeTravail("0412", LocalDate.of(2026, 8, 14), moi01, jean,
                new BigDecimal("18.5"), "Coussac-Bonneval", new BigDecimal("2314.5"), new BigDecimal("2323.0")));
        Intervention casse = new Intervention("A-2026-087", LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), "Courroie", moi01,
                em.persist(JeuDeDonnees.kevinFaure()), bon);
        casse.appliquerFranchise(new BigDecimal("150.00"));
        em.persist(casse);

        Facture f = facture("2026-0214", gaec);
        f.ajouterBon(bon);
        f.ajouterFranchise(casse);
        Long id = factures.save(f).getId();
        em.flush();
        em.clear();

        Facture relue = factures.findById(id).orElseThrow();

        assertThat(relue.getNumero()).isEqualTo("2026-0214");
        assertThat(relue.getMoisFacture()).isEqualTo(LocalDate.of(2026, 8, 1));
        assertThat(relue.getStatut()).isEqualTo(StatutFacture.EMISE);
        assertThat(relue.getExploitation().getRaisonSociale()).isEqualTo("GAEC des Trois Chênes");
        assertThat(relue.getBons()).extracting(BonDeTravail::getNumero).containsExactly("0412");
        assertThat(relue.getFranchises()).extracting(Intervention::getNumero).containsExactly("A-2026-087");
        assertThat(relue.totalHT()).isEqualByComparingTo("2703.00");   // 2 553,00 + 150,00
        assertThat(relue.getBons().get(0).estFacture()).isTrue();
    }

    @Test
    void le_numero_de_facture_est_unique() {
        factures.saveAndFlush(facture("2026-0214", gaec));
        assertThatThrownBy(() -> factures.saveAndFlush(facture("2026-0214", earl)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void dernier_numero_de_l_annee() {
        factures.save(facture("2026-0213", gaec));
        factures.save(facture("2026-0214", earl));
        Facture autreAnnee = new Facture("2025-0300", LocalDate.of(2025, 9, 5), gaec, YearMonth.of(2025, 8));
        factures.save(autreAnnee);
        em.flush();

        assertThat(factures.dernierNumero("2026-%")).contains("2026-0214");
        assertThat(factures.dernierNumero("2025-%")).contains("2025-0300");
        assertThat(factures.dernierNumero("2024-%")).isEmpty();
    }

    @Test
    void rechercher_par_exploitation_et_par_statut() {
        Facture a = factures.save(facture("2026-0001", gaec));
        Facture b = factures.save(facture("2026-0002", earl));
        b.marquerPayee();
        em.flush();

        assertThat(factures.rechercher(null, null)).containsExactly(a, b);
        assertThat(factures.rechercher(gaec.getId(), null)).containsExactly(a);
        assertThat(factures.rechercher(null, StatutFacture.PAYEE)).containsExactly(b);
        assertThat(factures.rechercher(earl.getId(), StatutFacture.EMISE)).isEmpty();
        assertThat(factures.findByStatut(StatutFacture.EMISE)).containsExactly(a);
        assertThat(factures.findByNumero("2026-0002")).contains(b);
        assertThat(factures.existsByNumero("2026-0001")).isTrue();
    }
}
