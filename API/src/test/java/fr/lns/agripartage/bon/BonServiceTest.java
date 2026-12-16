package fr.lns.agripartage.bon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.facture.Facture;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.materiel.OutilAttele;
import fr.lns.agripartage.reservation.Reservation;
import fr.lns.agripartage.salarie.Salarie;
import fr.lns.agripartage.securite.Acces;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Rejoue l'essai Swagger de la fiche F08 : le bon 0412 du document C. */
@DataJpaTest
@Import(BonService.class)
class BonServiceTest {

    /** Simulé : les droits sont testés dans DroitsTest. */
    @MockitoBean
    private Acces acces;

    @Autowired
    private TestEntityManager em;

    @Autowired
    private BonService service;

    @Autowired
    private BonDeTravailRepository bons;

    private Exploitation gaec;
    private Agriculteur jean;
    private Automoteur moi01;
    private OutilAttele cha01;
    private Salarie thomas;
    private Salarie kevin;
    private Reservation resa;

    @BeforeEach
    void preparer() {
        gaec = em.persist(JeuDeDonnees.gaecDesTroisChenes());
        jean = gaec.getRepresentant();
        moi01 = em.persist(JeuDeDonnees.moi01(em.persist(JeuDeDonnees.moissonneuse()), jean));
        cha01 = em.persist(JeuDeDonnees.cha01(em.persist(JeuDeDonnees.charrue()), jean));
        thomas = em.persist(JeuDeDonnees.thomasBrousse());
        kevin = em.persist(JeuDeDonnees.kevinFaure());
        resa = new Reservation(moi01, jean,
                LocalDateTime.of(2026, 8, 13, 7, 0), LocalDateTime.of(2026, 8, 14, 20, 0));
        resa.confirmer(List.of());
        em.persist(resa);
    }

    private BonCreation bon0412(BigDecimal compteurRetour) {
        return new BonCreation("0412", LocalDate.of(2026, 8, 14), moi01.getId(), jean.getId(), resa.getId(),
                new BigDecimal("18.5"), "Coussac-Bonneval", null,
                new BigDecimal("2314.5"), compteurRetour, thomas.getId(), new BigDecimal("8.5"));
    }

    @Test
    void le_bon_0412_vaut_2816_50_et_met_a_jour_le_compteur_de_MOI_01() {
        BonDetail bon = service.saisir(bon0412(new BigDecimal("2323.0")));

        assertThat(bon.montantHT()).isEqualByComparingTo("2816.50");
        assertThat(bon.reservationId()).isEqualTo(resa.getId());
        assertThat(bon.chauffeur()).isEqualTo("Thomas Brousse");
        assertThat(bon.facture()).isFalse();
        assertThat(moi01.getCompteurHoraire()).isEqualByComparingTo("2323.0");
    }

    @Test
    void un_compteur_de_retour_inferieur_au_depart_est_refuse() {
        assertThatThrownBy(() -> service.saisir(bon0412(new BigDecimal("2300.0"))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Le compteur de retour est inférieur au départ");
    }

    @Test
    void un_bon_sans_reservation_ni_chauffeur_est_accepte() {
        BonCreation depannage = new BonCreation("0413", LocalDate.of(2026, 8, 20), cha01.getId(), jean.getId(),
                null, new BigDecimal("6"), "Bessines", "Dépannage", null, null, null, null);
        BonDetail bon = service.saisir(depannage);
        assertThat(bon.reservationId()).isNull();
        assertThat(bon.chauffeurId()).isNull();
        assertThat(bon.montantHT()).isEqualByComparingTo("108.00");
    }

    @Test
    void un_numero_deja_utilise_est_refuse() {
        service.saisir(bon0412(new BigDecimal("2323.0")));
        assertThatThrownBy(() -> service.saisir(bon0412(new BigDecimal("2330.0"))))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("0412");
    }

    @Test
    void un_chauffeur_sans_heures_est_refuse() {
        BonCreation incomplet = new BonCreation("0414", LocalDate.of(2026, 8, 14), moi01.getId(), jean.getId(),
                null, new BigDecimal("5"), "Bessines", null,
                new BigDecimal("2314.5"), new BigDecimal("2320.0"), thomas.getId(), null);
        assertThatThrownBy(() -> service.saisir(incomplet)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void un_mecanicien_d_atelier_ne_peut_pas_conduire() {
        BonCreation avecKevin = new BonCreation("0414", LocalDate.of(2026, 8, 14), moi01.getId(), jean.getId(),
                null, new BigDecimal("5"), "Bessines", null,
                new BigDecimal("2314.5"), new BigDecimal("2320.0"), kevin.getId(), BigDecimal.ONE);
        assertThatThrownBy(() -> service.saisir(avecKevin)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void materiel_redacteur_reservation_ou_chauffeur_inconnu_donne_404() {
        assertThatThrownBy(() -> service.saisir(new BonCreation("0415", LocalDate.of(2026, 8, 14), 9999L,
                jean.getId(), null, BigDecimal.ONE, "Bessines", null, null, null, null, null)))
                .isInstanceOf(RessourceIntrouvableException.class).hasMessageContaining("Matériel");
        assertThatThrownBy(() -> service.saisir(new BonCreation("0415", LocalDate.of(2026, 8, 14), cha01.getId(),
                9999L, null, BigDecimal.ONE, "Bessines", null, null, null, null, null)))
                .isInstanceOf(RessourceIntrouvableException.class).hasMessageContaining("Agriculteur");
        assertThatThrownBy(() -> service.saisir(new BonCreation("0415", LocalDate.of(2026, 8, 14), cha01.getId(),
                jean.getId(), 9999L, BigDecimal.ONE, "Bessines", null, null, null, null, null)))
                .isInstanceOf(RessourceIntrouvableException.class).hasMessageContaining("Réservation");
        assertThatThrownBy(() -> service.saisir(new BonCreation("0415", LocalDate.of(2026, 8, 14), cha01.getId(),
                jean.getId(), null, BigDecimal.ONE, "Bessines", null, null, null, 9999L, BigDecimal.ONE)))
                .isInstanceOf(RessourceIntrouvableException.class).hasMessageContaining("Salarié");
        assertThatThrownBy(() -> service.detail(9999L)).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void lister_les_bons_d_une_exploitation_sur_un_mois() {
        service.saisir(bon0412(new BigDecimal("2323.0")));
        service.saisir(new BonCreation("0413", LocalDate.of(2026, 9, 2), cha01.getId(), jean.getId(),
                null, new BigDecimal("6"), "Bessines", null, null, null, null, null));

        assertThat(service.lister(gaec.getId(), YearMonth.of(2026, 8))).extracting(BonDetail::numero)
                .containsExactly("0412");
        assertThat(service.lister(gaec.getId(), YearMonth.of(2026, 9))).extracting(BonDetail::numero)
                .containsExactly("0413");
        assertThatThrownBy(() -> service.lister(9999L, YearMonth.of(2026, 8)))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void corriger_un_bon_non_facture_met_a_jour_le_montant_et_le_compteur() {
        BonDetail bon = service.saisir(bon0412(new BigDecimal("2323.0")));

        BonDetail corrige = service.corriger(bon.id(), new BonModification(new BigDecimal("20"),
                "Coussac-Bonneval", "Surface remesurée", new BigDecimal("2314.5"), new BigDecimal("2325.0")));

        assertThat(corrige.quantite()).isEqualByComparingTo("20");
        assertThat(corrige.montantHT()).isEqualByComparingTo("3023.50");   // 20 × 138 + 8,5 × 31
        assertThat(moi01.getCompteurHoraire()).isEqualByComparingTo("2325.0");
    }

    @Test
    void corriger_un_bon_deja_facture_est_refuse() {
        BonDetail bon = service.saisir(bon0412(new BigDecimal("2323.0")));
        Facture facture = em.persist(
                new Facture("2026-0214", LocalDate.of(2026, 9, 5), gaec, YearMonth.of(2026, 8)));
        facture.ajouterBon(bons.findById(bon.id()).orElseThrow());
        em.flush();
        em.clear();   // relit le bon en base : la clé étrangère facture_id a bien été écrite

        assertThatThrownBy(() -> service.corriger(bon.id(), new BonModification(new BigDecimal("20"),
                "Bessines", null, new BigDecimal("2314.5"), new BigDecimal("2325.0"))))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("facturé");
    }

    @Test
    void la_reservation_qui_a_un_bon_ne_peut_plus_etre_annulee() {
        service.saisir(bon0412(new BigDecimal("2323.0")));
        assertThatThrownBy(() -> resa.annuler()).isInstanceOf(IllegalStateException.class);
    }
}
