package fr.lns.agripartage.securite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.bon.BonCreation;
import fr.lns.agripartage.bon.BonModification;
import fr.lns.agripartage.bon.BonService;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.facture.Facture;
import fr.lns.agripartage.facture.FactureDto;
import fr.lns.agripartage.facture.FactureService;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.reservation.ReservationDemande;
import fr.lns.agripartage.reservation.ReservationService;
import fr.lns.agripartage.reservation.StatutReservation;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;

/** Droits qui dépendent des données : jean (GAEC) est responsable de MOI-01, pierre (EARL) ne l'est pas. */
@DataJpaTest
@Import({ReservationService.class, BonService.class, FactureService.class, Acces.class})
class DroitsTest {

    private static final YearMonth AOUT = YearMonth.of(2026, 8);

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ReservationService reservations;

    @Autowired
    private BonService bons;

    @Autowired
    private FactureService factures;

    private Agriculteur jean;
    private Agriculteur pierre;
    private Automoteur moi01;

    @BeforeEach
    void preparer() {
        jean = em.persist(JeuDeDonnees.gaecDesTroisChenes()).getRepresentant();
        pierre = em.persist(JeuDeDonnees.earlMazaud()).getRepresentant();
        moi01 = em.persist(JeuDeDonnees.moi01(em.persist(JeuDeDonnees.moissonneuse()), jean));
        em.persist(new Utilisateur("jean", "x", Role.RESPONSABLE, jean));
        em.persist(new Utilisateur("pierre", "x", Role.RESPONSABLE, pierre));
        em.persist(new Utilisateur("tresoriere", "x", Role.GESTION, null));
    }

    private ReservationDemande demandePour(Agriculteur demandeur) {
        return new ReservationDemande(moi01.getId(), demandeur.getId(),
                LocalDateTime.of(2026, 8, 13, 7, 0), LocalDateTime.of(2026, 8, 14, 20, 0));
    }

    private Long reservationDe(Agriculteur demandeur) {
        return em.persistAndGetId(new fr.lns.agripartage.reservation.Reservation(moi01, demandeur,
                LocalDateTime.of(2026, 8, 13, 7, 0), LocalDateTime.of(2026, 8, 14, 20, 0)), Long.class);
    }

    private BonCreation bonDe(Agriculteur redacteur) {
        return new BonCreation("0412", LocalDate.of(2026, 8, 14), moi01.getId(), redacteur.getId(), null,
                new BigDecimal("18.5"), "Coussac-Bonneval", null,
                new BigDecimal("2314.5"), new BigDecimal("2323.0"), null, null);
    }

    private Long bonEnregistreDe(Agriculteur redacteur) {
        return em.persistAndGetId(new fr.lns.agripartage.bon.BonDeTravail("0412", LocalDate.of(2026, 8, 14), moi01,
                redacteur, new BigDecimal("18.5"), "Coussac-Bonneval",
                new BigDecimal("2314.5"), new BigDecimal("2323.0")), Long.class);
    }

    private static BonModification correction() {
        return new BonModification(new BigDecimal("10"), "Bessines", null,
                new BigDecimal("2314.5"), new BigDecimal("2323.0"));
    }

    private static void refuse(ThrowingCallable action, String message) {
        assertThatThrownBy(action).isInstanceOf(AccessDeniedException.class).hasMessageContaining(message);
    }

    @Test
    @WithMockUser(username = "jean", roles = "RESPONSABLE")
    void le_responsable_du_materiel_confirme() {
        assertThat(reservations.confirmer(reservationDe(pierre)).statut()).isEqualTo(StatutReservation.CONFIRMEE);
    }

    @Test
    @WithMockUser(username = "pierre", roles = "RESPONSABLE")
    void le_responsable_d_un_autre_materiel_ne_confirme_pas() {
        Long id = reservationDe(pierre);
        refuse(() -> reservations.confirmer(id), "pas responsable de ce matériel");
    }

    @Test
    @WithMockUser(username = "tresoriere", roles = "GESTION")
    void la_gestion_ne_confirme_pas_a_la_place_du_responsable() {
        Long id = reservationDe(pierre);
        refuse(() -> reservations.confirmer(id), "pas celui d'un agriculteur");
    }

    @Test
    @WithMockUser(username = "pierre", roles = "ADHERENT")
    void un_adherent_reserve_et_annule_pour_lui_seulement() {
        Long deJean = reservationDe(jean);
        assertThat(reservations.annuler(reservations.demander(demandePour(pierre)).id()).statut())
                .isEqualTo(StatutReservation.ANNULEE);
        refuse(() -> reservations.demander(demandePour(jean)), "que pour vous-même");
        refuse(() -> reservations.annuler(deJean), "vos propres réservations");
    }

    @Test
    @WithMockUser(username = "tresoriere", roles = "GESTION")
    void la_gestion_agit_pour_un_adherent() {
        assertThatCode(() -> reservations.annuler(reservations.demander(demandePour(jean)).id()))
                .doesNotThrowAnyException();
        assertThat(bons.corriger(bons.saisir(bonDe(jean)).id(), correction()).commune()).isEqualTo("Bessines");
    }

    @Test
    @WithMockUser(username = "pierre", roles = "ADHERENT")
    void un_adherent_saisit_et_corrige_ses_bons_seulement() {
        refuse(() -> bons.saisir(bonDe(jean)), "saisir que vos propres bons");
        Long deJean = bonEnregistreDe(jean);
        refuse(() -> bons.corriger(deJean, correction()), "corriger que vos propres bons");
    }

    @Test
    @WithMockUser(username = "pierre", roles = "ADHERENT")
    void un_adherent_ne_lit_pas_les_bons_d_une_autre_exploitation() {
        Long deJean = bonEnregistreDe(jean);
        refuse(() -> bons.detail(deJean), "autre exploitation");
        refuse(() -> bons.lister(jean.getExploitation().getId(), AOUT), "autre exploitation");
        assertThat(bons.lister(pierre.getExploitation().getId(), AOUT)).isEmpty();
    }

    @Test
    @WithMockUser(username = "atelier", roles = "ATELIER")
    void l_atelier_lit_les_bons_pour_retrouver_l_origine_d_une_casse() {
        assertThat(bons.detail(bonEnregistreDe(jean)).numero()).isEqualTo("0412");
    }

    @Test
    @WithMockUser(username = "pierre", roles = "ADHERENT")
    void un_adherent_ne_voit_que_les_factures_de_son_exploitation() {
        LocalDate emission = LocalDate.of(2026, 9, 5);
        em.persist(new Facture("2026-0001", emission, jean.getExploitation(), AOUT));
        em.persist(new Facture("2026-0002", emission, pierre.getExploitation(), AOUT));

        assertThat(factures.lister(null, null)).extracting(FactureDto::numero).containsExactly("2026-0002");
        assertThat(factures.detail("2026-0002").numero()).isEqualTo("2026-0002");
        refuse(() -> factures.detail("2026-0001"), "autre exploitation");
        refuse(() -> factures.lister(jean.getExploitation().getId(), null), "autre exploitation");
    }
}
