package fr.lns.agripartage.reservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.materiel.OutilAttele;
import fr.lns.agripartage.materiel.EtatMateriel;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Règles métier de F06 (sans Spring ni base) : planning, chevauchement, cycle de vie. */
class ReservationTest {

    private Exploitation gaec;
    private Exploitation earl;
    private Automoteur moi01;
    private OutilAttele cha01;

    @BeforeEach
    void preparer() {
        gaec = JeuDeDonnees.gaecDesTroisChenes();
        earl = JeuDeDonnees.earlMazaud();
        moi01 = JeuDeDonnees.moi01(JeuDeDonnees.moissonneuse(), gaec.getRepresentant());
        cha01 = JeuDeDonnees.cha01(JeuDeDonnees.charrue(), gaec.getRepresentant());
    }

    /** Jour, mois, heure en 2026. */
    private static LocalDateTime le(int jour, int mois, int heure) {
        return LocalDateTime.of(2026, mois, jour, heure, 0);
    }

    // ---- le test exigé par le sujet (§3.4) : conflit du document B ----

    @Test
    void refuse_de_confirmer_une_reservation_qui_chevauche_une_reservation_confirmee() {
        // Document B : le GAEC a réservé MOI-01 du 13/08 7 h au 14/08 20 h, c'est confirmé.
        Reservation gaecR = new Reservation(moi01, gaec.getRepresentant(), le(13, 8, 7), le(14, 8, 20));
        gaecR.confirmer(List.of());

        // L'EARL Mazaud demande MOI-01 du 14/08 14 h au 15/08 20 h : ça chevauche.
        Reservation earlR = new Reservation(moi01, earl.getRepresentant(), le(14, 8, 14), le(15, 8, 20));

        assertThatThrownBy(() -> earlR.confirmer(List.of(gaecR)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Chevauchement");
        assertThat(earlR.getStatut()).isEqualTo(StatutReservation.DEMANDEE);   // rien n'a changé
    }

    // ---- création ----

    @Test
    void une_nouvelle_reservation_est_demandee_et_datee() {
        LocalDateTime avant = LocalDateTime.now();
        Reservation r = new Reservation(moi01, gaec.getRepresentant(), le(13, 8, 7), le(14, 8, 20));
        assertThat(r.getStatut()).isEqualTo(StatutReservation.DEMANDEE);
        assertThat(r.getDateHeureDemande()).isAfterOrEqualTo(avant);
        assertThat(r.getHeuresHorsQuota()).isEqualByComparingTo("0");
    }

    @Test
    void refuse_une_fin_egale_au_debut() {
        assertThatThrownBy(() -> new Reservation(moi01, gaec.getRepresentant(), le(20, 8, 8), le(20, 8, 8)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refuse_une_fin_avant_le_debut_ou_des_dates_nulles() {
        assertThatThrownBy(() -> new Reservation(moi01, gaec.getRepresentant(), le(20, 8, 12), le(20, 8, 8)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("postérieure");
        assertThatThrownBy(() -> new Reservation(moi01, gaec.getRepresentant(), null, le(20, 8, 8)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refuse_un_materiel_ou_un_demandeur_nul() {
        assertThatThrownBy(() -> new Reservation(null, gaec.getRepresentant(), le(20, 8, 8), le(20, 8, 12)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Reservation(moi01, null, le(20, 8, 8), le(20, 8, 12)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---- chevauchement ----

    @Test
    void des_periodes_contigues_ne_se_chevauchent_pas() {
        Reservation matin = new Reservation(moi01, gaec.getRepresentant(), le(20, 8, 8), le(20, 8, 12));
        Reservation apresMidi = new Reservation(moi01, earl.getRepresentant(), le(20, 8, 12), le(20, 8, 18));
        assertThat(matin.chevauche(apresMidi)).isFalse();
        assertThat(apresMidi.chevauche(matin)).isFalse();
    }

    @Test
    void une_periode_qui_commence_pendant_l_autre_chevauche() {
        Reservation a = new Reservation(moi01, gaec.getRepresentant(), le(13, 8, 7), le(14, 8, 20));
        Reservation b = new Reservation(moi01, earl.getRepresentant(), le(14, 8, 14), le(15, 8, 20));
        assertThat(a.chevauche(b)).isTrue();
        assertThat(b.chevauche(a)).isTrue();
    }

    @Test
    void une_periode_qui_en_contient_une_autre_chevauche() {
        Reservation grande = new Reservation(moi01, gaec.getRepresentant(), le(13, 8, 7), le(14, 8, 20));
        Reservation petite = new Reservation(moi01, earl.getRepresentant(), le(14, 8, 8), le(14, 8, 12));
        assertThat(grande.chevauche(petite)).isTrue();
        assertThat(petite.chevauche(grande)).isTrue();
    }

    @Test
    void des_periodes_separees_ne_se_chevauchent_pas() {
        Reservation lundi = new Reservation(moi01, gaec.getRepresentant(), le(17, 8, 8), le(17, 8, 18));
        Reservation mercredi = new Reservation(moi01, earl.getRepresentant(), le(19, 8, 8), le(19, 8, 18));
        assertThat(lundi.chevauche(mercredi)).isFalse();
    }

    @Test
    void deux_materiels_differents_ne_se_chevauchent_jamais() {
        Reservation moissonneuse = new Reservation(moi01, gaec.getRepresentant(), le(13, 8, 7), le(14, 8, 20));
        Reservation charrue = new Reservation(cha01, gaec.getRepresentant(), le(13, 8, 7), le(14, 8, 20));
        assertThat(moissonneuse.chevauche(charrue)).isFalse();
    }

    // ---- confirmer ----

    @Test
    void confirmer_sans_conflit_passe_a_confirmee() {
        Reservation r = new Reservation(moi01, gaec.getRepresentant(), le(13, 8, 7), le(14, 8, 20));
        r.confirmer(List.of());
        assertThat(r.getStatut()).isEqualTo(StatutReservation.CONFIRMEE);
    }

    @Test
    void confirmer_ignore_une_periode_contigue() {
        Reservation matin = new Reservation(moi01, gaec.getRepresentant(), le(20, 8, 8), le(20, 8, 12));
        matin.confirmer(List.of());
        Reservation apresMidi = new Reservation(moi01, earl.getRepresentant(), le(20, 8, 12), le(20, 8, 18));
        apresMidi.confirmer(List.of(matin));
        assertThat(apresMidi.getStatut()).isEqualTo(StatutReservation.CONFIRMEE);
    }

    @Test
    void confirmer_ne_se_compare_pas_a_elle_meme() {
        Reservation r = new Reservation(moi01, gaec.getRepresentant(), le(13, 8, 7), le(14, 8, 20));
        r.confirmer(List.of(r));
        assertThat(r.getStatut()).isEqualTo(StatutReservation.CONFIRMEE);
    }

    @Test
    void refuse_de_confirmer_si_le_materiel_est_en_panne() {
        moi01.changerEtat(EtatMateriel.EN_PANNE);
        Reservation r = new Reservation(moi01, gaec.getRepresentant(), le(20, 8, 8), le(20, 8, 12));
        assertThatThrownBy(() -> r.confirmer(List.of()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("MOI-01");
        assertThat(r.getStatut()).isEqualTo(StatutReservation.DEMANDEE);
    }

    @Test
    void refuse_de_confirmer_deux_fois() {
        Reservation r = new Reservation(moi01, gaec.getRepresentant(), le(20, 8, 8), le(20, 8, 12));
        r.confirmer(List.of());
        assertThatThrownBy(() -> r.confirmer(List.of())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void refuse_de_confirmer_une_reservation_annulee() {
        Reservation r = new Reservation(moi01, gaec.getRepresentant(), le(20, 8, 8), le(20, 8, 12));
        r.annuler();
        assertThatThrownBy(() -> r.confirmer(List.of())).isInstanceOf(IllegalStateException.class);
    }

    // ---- annuler ----

    @Test
    void annuler_une_reservation_demandee() {
        Reservation r = new Reservation(moi01, gaec.getRepresentant(), le(20, 8, 8), le(20, 8, 12));
        r.annuler();
        assertThat(r.getStatut()).isEqualTo(StatutReservation.ANNULEE);
    }

    @Test
    void annuler_une_reservation_confirmee_libere_la_periode() {
        Reservation gaecR = new Reservation(moi01, gaec.getRepresentant(), le(13, 8, 7), le(14, 8, 20));
        gaecR.confirmer(List.of());
        gaecR.annuler();
        assertThat(gaecR.getStatut()).isEqualTo(StatutReservation.ANNULEE);
    }

    @Test
    void refuse_d_annuler_deux_fois() {
        Reservation r = new Reservation(moi01, gaec.getRepresentant(), le(20, 8, 8), le(20, 8, 12));
        r.annuler();
        assertThatThrownBy(r::annuler)
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("déjà annulée");
    }

    // ---- durée ----

    @Test
    void la_duree_est_calculee_en_heures_decimales() {
        Reservation r = new Reservation(moi01, gaec.getRepresentant(), le(13, 8, 7), le(14, 8, 20));
        assertThat(r.dureeHeures()).isEqualByComparingTo("37");
        Reservation demi = new Reservation(moi01, gaec.getRepresentant(),
                LocalDateTime.of(2026, 8, 20, 8, 0), LocalDateTime.of(2026, 8, 20, 9, 30));
        assertThat(demi.dureeHeures()).isEqualByComparingTo("1.5");
    }
}
