package fr.lns.agripartage.bon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.facture.Facture;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.materiel.OutilAttele;
import fr.lns.agripartage.reservation.Reservation;
import fr.lns.agripartage.salarie.Salarie;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Règles métier de F08 (sans Spring ni base) : validation, chauffeur, rattachement, montant. */
class BonDeTravailTest {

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

    private static BigDecimal d(String valeur) {
        return new BigDecimal(valeur);
    }

    /** Le bon 0412 du document C. */
    private BonDeTravail bon0412() {
        return new BonDeTravail("0412", LocalDate.of(2026, 8, 14), moi01,
                gaec.getRepresentant(), d("18.5"), "Coussac-Bonneval", d("2314.5"), d("2323.0"));
    }

    private Reservation reservationConfirmee(Automoteur materiel, int jourDebut, int jourFin) {
        Reservation r = new Reservation(materiel, gaec.getRepresentant(),
                LocalDateTime.of(2026, 8, jourDebut, 7, 0), LocalDateTime.of(2026, 8, jourFin, 20, 0));
        r.confirmer(List.of());
        return r;
    }

    // ---- montant : document C ----

    @Test
    void bon_0412_moisson_avec_chauffeur() {
        BonDeTravail bon = bon0412();
        bon.affecterChauffeur(JeuDeDonnees.thomasBrousse(), d("8.5"));
        // 18,5 ha × 138,00 € = 2 553,00 € + 8,5 h × 31,00 € = 263,50 €
        assertThat(bon.montantHT()).isEqualByComparingTo("2816.50");
    }

    @Test
    void sans_chauffeur_le_montant_est_celui_de_la_machine_seule() {
        assertThat(bon0412().montantHT()).isEqualByComparingTo("2553.00");
    }

    @Test
    void un_bon_2025_utilise_le_tarif_2025() {
        BonDeTravail bon = new BonDeTravail("0390", LocalDate.of(2025, 8, 14), moi01,
                gaec.getRepresentant(), d("10"), "Bessines", d("2000.0"), d("2010.0"));
        assertThat(bon.montantHT()).isEqualByComparingTo("1320.00");   // 10 ha × 132,00 €
    }

    @Test
    void une_annee_sans_tarif_est_refusee() {
        BonDeTravail bon = new BonDeTravail("0500", LocalDate.of(2027, 8, 14), moi01,
                gaec.getRepresentant(), d("10"), "Bessines", d("2000.0"), d("2010.0"));
        assertThatThrownBy(bon::montantHT)
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("2027");
    }

    @Test
    void le_taux_du_chauffeur_est_fige_a_la_saisie() {
        Salarie thomas = JeuDeDonnees.thomasBrousse();
        BonDeTravail bon = bon0412();
        bon.affecterChauffeur(thomas, d("8.5"));
        thomas.modifierTauxHoraire(d("35.00"));   // augmentation après la saisie
        assertThat(bon.getTauxHoraireChauffeur()).isEqualByComparingTo("31.00");
        assertThat(bon.montantHT()).isEqualByComparingTo("2816.50");
    }

    // ---- constructeur ----

    @Test
    void refuse_une_quantite_nulle() {
        assertThatThrownBy(() -> new BonDeTravail("0413", LocalDate.of(2026, 8, 15), moi01,
                gaec.getRepresentant(), BigDecimal.ZERO, "Bessines", d("2323.0"), d("2330.0")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refuse_un_compteur_de_retour_inferieur_au_depart() {
        assertThatThrownBy(() -> new BonDeTravail("0413", LocalDate.of(2026, 8, 15), moi01,
                gaec.getRepresentant(), d("5"), "Bessines", d("2314.5"), d("2300.0")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("inférieur au départ");
    }

    @Test
    void un_automoteur_exige_ses_compteurs() {
        assertThatThrownBy(() -> new BonDeTravail("0413", LocalDate.of(2026, 8, 15), moi01,
                gaec.getRepresentant(), d("5"), "Bessines", null, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Compteurs");
    }

    @Test
    void un_outil_attele_refuse_un_compteur() {
        assertThatThrownBy(() -> new BonDeTravail("0414", LocalDate.of(2026, 8, 15), cha01,
                gaec.getRepresentant(), d("6"), "Bessines", d("1.0"), d("2.0")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("compteur horaire");
    }

    @Test
    void un_outil_attele_sans_compteur_est_accepte() {
        BonDeTravail bon = new BonDeTravail("0414", LocalDate.of(2026, 8, 15), cha01,
                gaec.getRepresentant(), d("6"), "Bessines", null, null);
        assertThat(bon.montantHT()).isEqualByComparingTo("108.00");   // 6 ha × 18,00 €
    }

    @Test
    void numero_commune_date_materiel_et_redacteur_sont_obligatoires() {
        assertThatThrownBy(() -> new BonDeTravail(" ", LocalDate.of(2026, 8, 15), cha01,
                gaec.getRepresentant(), d("6"), "Bessines", null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BonDeTravail("0415", LocalDate.of(2026, 8, 15), cha01,
                gaec.getRepresentant(), d("6"), " ", null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BonDeTravail("0415", null, cha01,
                gaec.getRepresentant(), d("6"), "Bessines", null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BonDeTravail("0415", LocalDate.of(2026, 8, 15), null,
                gaec.getRepresentant(), d("6"), "Bessines", null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BonDeTravail("0415", LocalDate.of(2026, 8, 15), cha01,
                null, d("6"), "Bessines", null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---- chauffeur ----

    @Test
    void refuse_un_mecanicien_d_atelier_comme_chauffeur() {
        BonDeTravail bon = bon0412();
        assertThatThrownBy(() -> bon.affecterChauffeur(JeuDeDonnees.kevinFaure(), BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("S03");
    }

    @Test
    void un_seul_chauffeur_par_bon() {
        BonDeTravail bon = bon0412();
        bon.affecterChauffeur(JeuDeDonnees.thomasBrousse(), d("8.5"));
        assertThatThrownBy(() -> bon.affecterChauffeur(JeuDeDonnees.thomasBrousse(), d("1")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void refuse_des_heures_de_chauffeur_nulles() {
        BonDeTravail bon = bon0412();
        assertThatThrownBy(() -> bon.affecterChauffeur(JeuDeDonnees.thomasBrousse(), BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---- réservation ----

    @Test
    void un_bon_peut_exister_sans_reservation() {
        BonDeTravail depannage = bon0412();
        assertThat(depannage.getReservation()).isNull();
        assertThat(depannage.montantHT()).isPositive();
    }

    @Test
    void rattacher_a_la_reservation_confirmee_du_meme_materiel() {
        Reservation resa = reservationConfirmee(moi01, 13, 14);
        BonDeTravail bon = bon0412();
        bon.rattacher(resa);
        assertThat(bon.getReservation()).isSameAs(resa);
        assertThat(resa.getBons()).containsExactly(bon);
    }

    @Test
    void une_reservation_de_3_jours_peut_donner_3_bons() {
        Reservation resa = reservationConfirmee(moi01, 13, 15);
        for (int jour = 13; jour <= 15; jour++) {
            BonDeTravail bon = new BonDeTravail("04" + jour, LocalDate.of(2026, 8, jour), moi01,
                    gaec.getRepresentant(), d("6"), "Bessines", d("2314.5"), d("2320.0"));
            bon.rattacher(resa);
        }
        assertThat(resa.getBons()).hasSize(3);
    }

    @Test
    void refuse_le_rattachement_a_une_reservation_d_un_autre_materiel() {
        Automoteur autre = new Automoteur("TRA-01", "Tracteur", "John Deere", "6120", null, null,
                JeuDeDonnees.moissonneuse(), earl.getRepresentant(), 120, d("100.0"), null);
        Reservation resaAutre = reservationConfirmee(autre, 13, 14);
        assertThatThrownBy(() -> bon0412().rattacher(resaAutre))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("autre matériel");
    }

    @Test
    void refuse_le_rattachement_a_une_reservation_non_confirmee() {
        Reservation demandee = new Reservation(moi01, gaec.getRepresentant(),
                LocalDateTime.of(2026, 8, 13, 7, 0), LocalDateTime.of(2026, 8, 14, 20, 0));
        assertThatThrownBy(() -> bon0412().rattacher(demandee))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("confirmée");
    }

    @Test
    void refuse_un_bon_hors_de_la_periode_reservee() {
        Reservation resa = reservationConfirmee(moi01, 13, 14);
        BonDeTravail horsPeriode = new BonDeTravail("0420", LocalDate.of(2026, 8, 20), moi01,
                gaec.getRepresentant(), d("5"), "Bessines", d("2323.0"), d("2328.0"));
        assertThatThrownBy(() -> horsPeriode.rattacher(resa))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("hors de la période");
    }

    @Test
    void on_n_annule_pas_une_reservation_qui_a_un_bon() {
        Reservation resa = reservationConfirmee(moi01, 13, 14);
        bon0412().rattacher(resa);
        assertThatThrownBy(resa::annuler)
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("bon de travail");
    }

    // ---- correction et facturation ----

    @Test
    void corriger_un_bon_non_facture() {
        BonDeTravail bon = bon0412();
        bon.corriger(d("20"), "Bessines", "Parcelle humide", d("2314.5"), d("2325.0"));
        assertThat(bon.getQuantite()).isEqualByComparingTo("20");
        assertThat(bon.getCommune()).isEqualTo("Bessines");
        assertThat(bon.getObservations()).isEqualTo("Parcelle humide");
        assertThat(bon.getCompteurRetour()).isEqualByComparingTo("2325.0");
    }

    @Test
    void refuse_de_corriger_un_bon_deja_facture() {
        BonDeTravail bon = bon0412();
        new Facture("2026-0214", LocalDate.of(2026, 9, 5), gaec, YearMonth.of(2026, 8)).ajouterBon(bon);
        assertThat(bon.estFacture()).isTrue();
        assertThatThrownBy(() -> bon.corriger(d("20"), "Bessines", null, d("2314.5"), d("2325.0")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("déjà facturé");
        assertThat(bon.getQuantite()).isEqualByComparingTo("18.5");   // inchangé
    }

    @Test
    void la_correction_applique_les_memes_regles_que_la_saisie() {
        BonDeTravail bon = bon0412();
        assertThatThrownBy(() -> bon.corriger(BigDecimal.ZERO, "Bessines", null, d("2314.5"), d("2323.0")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> bon.corriger(d("5"), "Bessines", null, d("2314.5"), d("2300.0")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void les_observations_sont_limitees_a_500_caracteres() {
        BonDeTravail bon = bon0412();
        assertThatThrownBy(() -> bon.noter("x".repeat(501))).isInstanceOf(IllegalArgumentException.class);
        bon.noter("RAS");
        assertThat(bon.getObservations()).isEqualTo("RAS");
    }
}
