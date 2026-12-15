package fr.lns.agripartage.bon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.salarie.Salarie;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class BonDeTravailRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private BonDeTravailRepository bons;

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

    private BonDeTravail bon(String numero, Agriculteur redacteur, LocalDate date) {
        return new BonDeTravail(numero, date, moi01, redacteur, new BigDecimal("5"), "Bessines",
                new BigDecimal("2314.5"), new BigDecimal("2320.0"));
    }

    @Test
    void enregistre_puis_relit_un_bon_avec_son_chauffeur_et_son_taux_fige() {
        Salarie thomas = em.persist(JeuDeDonnees.thomasBrousse());
        BonDeTravail bon = bon("0412", jean, LocalDate.of(2026, 8, 14));
        bon.affecterChauffeur(thomas, new BigDecimal("8.5"));
        bon.noter("Moisson du blé");
        Long id = bons.save(bon).getId();
        em.flush();
        em.clear();

        BonDeTravail relu = bons.findById(id).orElseThrow();

        assertThat(relu.getNumero()).isEqualTo("0412");
        assertThat(relu.getChauffeur().getMatricule()).isEqualTo("S02");
        assertThat(relu.getHeuresChauffeur()).isEqualByComparingTo("8.5");
        assertThat(relu.getTauxHoraireChauffeur()).isEqualByComparingTo("31.00");
        assertThat(relu.getObservations()).isEqualTo("Moisson du blé");
        assertThat(relu.getCompteurRetour()).isEqualByComparingTo("2320.0");
        assertThat(relu.estFacture()).isFalse();
    }

    @Test
    void le_numero_de_bon_est_unique() {
        bons.saveAndFlush(bon("0412", jean, LocalDate.of(2026, 8, 14)));
        assertThatThrownBy(() -> bons.saveAndFlush(bon("0412", jean, LocalDate.of(2026, 8, 15))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void existsByNumero() {
        bons.saveAndFlush(bon("0412", jean, LocalDate.of(2026, 8, 14)));
        assertThat(bons.existsByNumero("0412")).isTrue();
        assertThat(bons.existsByNumero("9999")).isFalse();
    }

    @Test
    void les_bons_d_une_exploitation_sur_un_mois() {
        Agriculteur pierre = earl.getRepresentant();
        BonDeTravail aout = bons.save(bon("0412", jean, LocalDate.of(2026, 8, 14)));
        BonDeTravail finAout = bons.save(bon("0413", jean, LocalDate.of(2026, 8, 31)));
        bons.save(bon("0390", jean, LocalDate.of(2026, 7, 31)));       // mois précédent
        bons.save(bon("0420", jean, LocalDate.of(2026, 9, 1)));        // mois suivant
        bons.save(bon("0430", pierre, LocalDate.of(2026, 8, 14)));     // autre exploitation
        em.flush();

        assertThat(bons.findByRedacteurExploitationAndDateBetween(gaec,
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31)))
                .containsExactlyInAnyOrder(aout, finAout);
    }
}
