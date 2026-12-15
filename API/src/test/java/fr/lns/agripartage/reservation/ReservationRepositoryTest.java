package fr.lns.agripartage.reservation;

import static org.assertj.core.api.Assertions.assertThat;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.materiel.MaterielRepository;
import fr.lns.agripartage.materiel.OutilAttele;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
class ReservationRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private MaterielRepository materiels;

    private Agriculteur jean;
    private Agriculteur pierre;
    private Automoteur moi01;
    private OutilAttele cha01;

    @BeforeEach
    void preparer() {
        jean = em.persist(JeuDeDonnees.gaecDesTroisChenes()).getRepresentant();
        pierre = em.persist(JeuDeDonnees.earlMazaud()).getRepresentant();
        moi01 = em.persist(JeuDeDonnees.moi01(em.persist(JeuDeDonnees.moissonneuse()), jean));
        cha01 = em.persist(JeuDeDonnees.cha01(em.persist(JeuDeDonnees.charrue()), jean));
    }

    private static LocalDateTime le(int jour, int mois, int heure) {
        return LocalDateTime.of(2026, mois, jour, heure, 0);
    }

    private Reservation enregistrer(Reservation r, boolean confirmee) {
        if (confirmee) {
            r.confirmer(List.of());
        }
        return reservations.save(r);
    }

    @Test
    void enregistre_puis_relit_une_reservation() {
        Long id = enregistrer(new Reservation(moi01, jean, le(13, 8, 7), le(14, 8, 20)), false).getId();
        em.flush();
        em.clear();

        Reservation relue = reservations.findById(id).orElseThrow();

        assertThat(relue.getStatut()).isEqualTo(StatutReservation.DEMANDEE);
        assertThat(relue.getDebut()).isEqualTo(le(13, 8, 7));
        assertThat(relue.getFin()).isEqualTo(le(14, 8, 20));
        assertThat(relue.getDateHeureDemande()).isNotNull();
        assertThat(relue.getMateriel().getNumeroInventaire()).isEqualTo("MOI-01");
        assertThat(relue.getDemandeur().getPrenom()).isEqualTo("Jean");
        assertThat(relue.dureeHeures()).isEqualByComparingTo("37");
    }

    @Test
    void chevauchements_ne_renvoie_que_la_reservation_confirmee_qui_chevauche() {
        Reservation confirmee = enregistrer(new Reservation(moi01, jean, le(13, 8, 7), le(14, 8, 20)), true);
        enregistrer(new Reservation(moi01, pierre, le(14, 8, 8), le(14, 8, 12)), false);   // demandée
        Reservation nouvelle = enregistrer(new Reservation(moi01, pierre, le(14, 8, 14), le(15, 8, 20)), false);
        em.flush();

        List<Reservation> conflits = reservations.chevauchements(moi01, StatutReservation.CONFIRMEE,
                nouvelle.getId(), nouvelle.getDebut(), nouvelle.getFin());

        assertThat(conflits).containsExactly(confirmee);
    }

    @Test
    void chevauchements_ignore_les_periodes_contigues_ou_separees() {
        enregistrer(new Reservation(moi01, jean, le(20, 8, 8), le(20, 8, 12)), true);
        enregistrer(new Reservation(moi01, jean, le(22, 8, 8), le(22, 8, 12)), true);
        Reservation nouvelle = enregistrer(new Reservation(moi01, pierre, le(20, 8, 12), le(20, 8, 18)), false);
        em.flush();

        assertThat(reservations.chevauchements(moi01, StatutReservation.CONFIRMEE,
                nouvelle.getId(), nouvelle.getDebut(), nouvelle.getFin())).isEmpty();
    }

    @Test
    void chevauchements_ignore_un_autre_materiel_et_la_reservation_elle_meme() {
        enregistrer(new Reservation(cha01, jean, le(13, 8, 7), le(14, 8, 20)), true);   // autre matériel
        Reservation elleMeme = enregistrer(new Reservation(moi01, jean, le(13, 8, 7), le(14, 8, 20)), true);
        em.flush();

        assertThat(reservations.chevauchements(moi01, StatutReservation.CONFIRMEE,
                elleMeme.getId(), elleMeme.getDebut(), elleMeme.getFin())).isEmpty();
    }

    @Test
    void planning_est_trie_par_debut_et_filtrable() {
        Reservation tard = enregistrer(new Reservation(moi01, jean, le(20, 8, 8), le(20, 8, 12)), false);
        Reservation tot = enregistrer(new Reservation(moi01, jean, le(13, 8, 7), le(14, 8, 20)), true);
        Reservation charrue = enregistrer(new Reservation(cha01, pierre, le(17, 8, 8), le(18, 8, 18)), false);
        em.flush();

        assertThat(reservations.planning(null, null, null, null)).containsExactly(tot, charrue, tard);
        assertThat(reservations.planning(moi01.getId(), null, null, null)).containsExactly(tot, tard);
        assertThat(reservations.planning(null, StatutReservation.CONFIRMEE, null, null)).containsExactly(tot);
        assertThat(reservations.planning(null, null, le(16, 8, 0), le(19, 8, 0))).containsExactly(charrue);
    }

    @Test
    void findByIdPourMiseAJour_renvoie_le_materiel_verrouille() {
        em.flush();
        em.clear();

        assertThat(materiels.findByIdPourMiseAJour(moi01.getId()))
                .isPresent().get().extracting(m -> m.getNumeroInventaire()).isEqualTo("MOI-01");
        assertThat(materiels.findByIdPourMiseAJour(99999L)).isEmpty();
    }
}
