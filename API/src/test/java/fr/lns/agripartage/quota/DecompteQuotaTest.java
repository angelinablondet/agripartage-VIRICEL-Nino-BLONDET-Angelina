package fr.lns.agripartage.quota;

import static org.assertj.core.api.Assertions.assertThat;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.reservation.ReservationDemande;
import fr.lns.agripartage.reservation.ReservationDto;
import fr.lns.agripartage.reservation.ReservationService;
import fr.lns.agripartage.securite.Acces;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Confirmer une réservation décompte le quota : les deux vrais services, sur H2. */
@DataJpaTest
@Import({ReservationService.class, QuotaService.class})
class DecompteQuotaTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2026, 8, 13, 7, 0);

    /** Simulé : les droits sont testés dans DroitsTest. */
    @MockitoBean
    private Acces acces;

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ReservationService reservations;

    @Autowired
    private QuotaService quotas;

    private Exploitation gaec;
    private Agriculteur jean;
    private Agriculteur pierre;
    private Categorie moissonneuse;
    private Materiel moi01;

    @BeforeEach
    void preparer() {
        gaec = em.persist(JeuDeDonnees.gaecDesTroisChenes());
        jean = gaec.getRepresentant();
        pierre = em.persist(JeuDeDonnees.earlMazaud()).getRepresentant();
        moissonneuse = em.persist(JeuDeDonnees.moissonneuse());
        moi01 = em.persist(JeuDeDonnees.moi01(moissonneuse, jean));
    }

    private void definirVingtHeures() {
        quotas.definir(gaec.getId(), new QuotaCreation(moissonneuse.getId(), 2026, new BigDecimal("20")));
    }

    /** Chaque étape repart de la base, comme deux requêtes HTTP successives. */
    private ReservationDto reserver(Agriculteur demandeur, LocalDateTime debut, int heures) {
        Long id = reservations.demander(new ReservationDemande(moi01.getId(), demandeur.getId(),
                debut, debut.plusHours(heures))).id();
        viderLeCache();
        ReservationDto confirmee = reservations.confirmer(id);
        viderLeCache();
        return confirmee;
    }

    private void viderLeCache() {
        em.flush();
        em.clear();
    }

    private QuotaDto quotaDuGaec() {
        return quotas.lister(gaec.getId(), 2026).getFirst();
    }

    @Test
    void confirmer_37_heures_pour_20_prevues_depasse_le_quota() {
        definirVingtHeures();
        assertThat(quotas.depasses(2026)).isEmpty();

        assertThat(reserver(jean, DEBUT, 37).heuresHorsQuota()).isEqualByComparingTo("17");
        assertThat(reserver(jean, DEBUT.plusDays(7), 6).heuresHorsQuota()).isEqualByComparingTo("6");

        assertThat(quotaDuGaec().heuresConsommees()).isEqualByComparingTo("43");
        assertThat(quotaDuGaec().heuresRestantes()).isEqualByComparingTo("0");
        assertThat(quotas.depasses(2026)).singleElement()
                .satisfies(q -> assertThat(q.exploitation()).isEqualTo(gaec.getRaisonSociale()));
        assertThat(quotas.depasses(2025)).isEmpty();
    }

    @Test
    void une_demande_non_confirmee_et_une_reservation_annulee_ne_comptent_pas() {
        definirVingtHeures();
        reservations.demander(new ReservationDemande(moi01.getId(), jean.getId(), DEBUT, DEBUT.plusHours(5)));
        ReservationDto confirmee = reserver(jean, DEBUT.plusDays(7), 37);

        assertThat(reservations.annuler(confirmee.id()).heuresHorsQuota()).isEqualByComparingTo("0");
        viderLeCache();

        assertThat(quotaDuGaec().heuresConsommees()).isEqualByComparingTo("0");
        assertThat(quotaDuGaec().depasse()).isFalse();
    }

    @Test
    void sans_quota_defini_la_confirmation_fonctionne_quand_meme() {
        definirVingtHeures();   // celui du GAEC, pas de l'EARL

        assertThat(reserver(pierre, DEBUT, 37).heuresHorsQuota()).isEqualByComparingTo("0");
        assertThat(quotaDuGaec().heuresConsommees()).isEqualByComparingTo("0");
    }
}
