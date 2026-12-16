package fr.lns.agripartage.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.materiel.EtatMateriel;
import fr.lns.agripartage.securite.Acces;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Rejoue l'essai Swagger de la fiche F06 : le conflit du document B. */
@DataJpaTest
@Import(ReservationService.class)
class ReservationServiceTest {

    /** Simulé : les droits sont testés dans DroitsTest. */
    @MockitoBean
    private Acces acces;

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ReservationService service;

    private Agriculteur jean;
    private Agriculteur pierre;
    private Automoteur moi01;

    @BeforeEach
    void preparer() {
        jean = em.persist(JeuDeDonnees.gaecDesTroisChenes()).getRepresentant();
        pierre = em.persist(JeuDeDonnees.earlMazaud()).getRepresentant();
        moi01 = em.persist(JeuDeDonnees.moi01(em.persist(JeuDeDonnees.moissonneuse()), jean));
    }

    private static LocalDateTime le(int jour, int mois, int heure) {
        return LocalDateTime.of(2026, mois, jour, heure, 0);
    }

    private ReservationDemande demande(Agriculteur a, LocalDateTime debut, LocalDateTime fin) {
        return new ReservationDemande(moi01.getId(), a.getId(), debut, fin);
    }

    @Test
    void le_conflit_du_document_B_est_refuse() {
        ReservationDto gaec = service.demander(demande(jean, le(13, 8, 7), le(14, 8, 20)));
        assertThat(gaec.statut()).isEqualTo(StatutReservation.DEMANDEE);
        assertThat(service.confirmer(gaec.id()).statut()).isEqualTo(StatutReservation.CONFIRMEE);

        ReservationDto earl = service.demander(demande(pierre, le(14, 8, 14), le(15, 8, 20)));
        assertThat(earl.statut()).isEqualTo(StatutReservation.DEMANDEE);

        assertThatThrownBy(() -> service.confirmer(earl.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Chevauchement avec une réservation confirmée");
    }

    @Test
    void apres_annulation_de_la_premiere_la_seconde_peut_etre_confirmee() {
        ReservationDto gaec = service.demander(demande(jean, le(13, 8, 7), le(14, 8, 20)));
        service.confirmer(gaec.id());
        ReservationDto earl = service.demander(demande(pierre, le(14, 8, 14), le(15, 8, 20)));

        service.annuler(gaec.id());

        assertThat(service.confirmer(earl.id()).statut()).isEqualTo(StatutReservation.CONFIRMEE);
    }

    @Test
    void deux_demandes_sur_la_meme_periode_sont_permises_mais_une_seule_est_confirmable() {
        ReservationDto a = service.demander(demande(jean, le(13, 8, 7), le(14, 8, 20)));
        ReservationDto b = service.demander(demande(pierre, le(13, 8, 7), le(14, 8, 20)));

        service.confirmer(a.id());

        assertThatThrownBy(() -> service.confirmer(b.id())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void le_planning_est_trie_et_filtrable() {
        service.demander(demande(pierre, le(20, 8, 8), le(20, 8, 12)));
        ReservationDto premiere = service.demander(demande(jean, le(13, 8, 7), le(14, 8, 20)));
        service.confirmer(premiere.id());

        assertThat(service.lister(null, null, null, null)).extracting(ReservationDto::debut)
                .containsExactly(le(13, 8, 7), le(20, 8, 8));
        assertThat(service.lister(moi01.getId(), StatutReservation.CONFIRMEE, null, null)).hasSize(1);
        assertThat(service.reservationsDuMateriel(moi01.getId())).hasSize(2);
    }

    @Test
    void refuse_de_confirmer_un_materiel_en_panne() {
        ReservationDto r = service.demander(demande(jean, le(13, 8, 7), le(14, 8, 20)));
        moi01.changerEtat(EtatMateriel.EN_PANNE);
        assertThatThrownBy(() -> service.confirmer(r.id()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("MOI-01");
    }

    @Test
    void refuse_d_annuler_deux_fois() {
        ReservationDto r = service.demander(demande(jean, le(13, 8, 7), le(14, 8, 20)));
        service.annuler(r.id());
        assertThatThrownBy(() -> service.annuler(r.id())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void une_periode_incoherente_est_refusee() {
        assertThatThrownBy(() -> service.demander(demande(jean, le(14, 8, 20), le(13, 8, 7))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void materiel_agriculteur_ou_reservation_inconnu_donne_404() {
        assertThatThrownBy(() -> service.demander(new ReservationDemande(9999L, jean.getId(),
                le(13, 8, 7), le(14, 8, 20))))
                .isInstanceOf(RessourceIntrouvableException.class).hasMessageContaining("Matériel");
        assertThatThrownBy(() -> service.demander(new ReservationDemande(moi01.getId(), 9999L,
                le(13, 8, 7), le(14, 8, 20))))
                .isInstanceOf(RessourceIntrouvableException.class).hasMessageContaining("Agriculteur");
        assertThatThrownBy(() -> service.confirmer(9999L))
                .isInstanceOf(RessourceIntrouvableException.class).hasMessageContaining("Réservation");
        assertThatThrownBy(() -> service.reservationsDuMateriel(9999L))
                .isInstanceOf(RessourceIntrouvableException.class);
    }
}
