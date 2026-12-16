package fr.lns.agripartage.atelier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.bon.BonDeTravail;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.facture.Facture;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.salarie.Salarie;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

/** Rejoue l'essai Swagger de la fiche F09 : la casse A-2026-087 du document D. */
@DataJpaTest
@Import(InterventionService.class)
class InterventionServiceTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private InterventionService service;

    private Exploitation gaec;
    private Materiel moi01;
    private Materiel cha01;
    private Salarie kevin;
    private BonDeTravail bon0412;

    @BeforeEach
    void preparer() {
        gaec = em.persist(JeuDeDonnees.gaecDesTroisChenes());
        Agriculteur jean = gaec.getRepresentant();
        moi01 = em.persist(JeuDeDonnees.moi01(em.persist(JeuDeDonnees.moissonneuse()), jean));
        cha01 = em.persist(JeuDeDonnees.cha01(em.persist(JeuDeDonnees.charrue()), jean));
        kevin = em.persist(JeuDeDonnees.kevinFaure());
        bon0412 = em.persist(new BonDeTravail("0412", LocalDate.of(2026, 8, 14), moi01, jean,
                new BigDecimal("18.5"), "Coussac-Bonneval", new BigDecimal("2314.5"), new BigDecimal("2323.0")));
    }

    private InterventionCreation fiche(TypeIntervention type, Materiel materiel, Long bonOrigineId) {
        return new InterventionCreation("A-2026-087", LocalDate.of(2026, 8, 16), type, new BigDecimal("3.5"),
                "Remplacement de la courroie du batteur", materiel.getId(), kevin.getId(), bonOrigineId);
    }

    private InterventionDto casse() {
        return service.creer(fiche(TypeIntervention.REPARATION_CASSE, moi01, bon0412.getId()));
    }

    private static Franchise franchise(String montant) {
        return new Franchise(new BigDecimal(montant));
    }

    @Test
    void la_casse_garde_son_bon_et_sa_franchise_en_base() {
        InterventionDto casse = casse();
        assertThat(casse.montantFranchise()).isNull();

        service.appliquerFranchise(casse.id(), franchise("150.00"));
        em.flush();
        em.clear();   // la relecture vient vraiment de la base

        InterventionDto relue = service.detail(casse.id());
        assertThat(relue.bonOrigineId()).isEqualTo(bon0412.getId());
        assertThat(relue.bonOrigine()).isEqualTo("0412");
        assertThat(relue.montantFranchise()).isEqualByComparingTo("150.00");
        assertThat(relue.refacturee()).isFalse();
    }

    @Test
    void une_panne_n_a_ni_bon_ni_franchise() {
        InterventionDto panne = service.creer(fiche(TypeIntervention.REPARATION_PANNE, moi01, null));

        assertThat(panne.bonOrigineId()).isNull();
        assertThatThrownBy(() -> service.appliquerFranchise(panne.id(), franchise("150.00")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Seule une réparation après casse");
    }

    @Test
    void refuse_une_casse_sans_bon_ou_avec_le_bon_d_un_autre_materiel() {
        assertThatThrownBy(() -> service.creer(fiche(TypeIntervention.REPARATION_CASSE, moi01, null)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("bon de travail d'origine");
        assertThatThrownBy(() -> service.creer(fiche(TypeIntervention.REPARATION_CASSE, cha01, bon0412.getId())))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("autre matériel");
    }

    @Test
    void un_bon_d_origine_inconnu_est_introuvable() {
        assertThatThrownBy(() -> service.creer(fiche(TypeIntervention.REPARATION_CASSE, moi01, 999L)))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void une_franchise_deja_facturee_ne_change_plus() {
        InterventionDto casse = casse();
        service.appliquerFranchise(casse.id(), franchise("150.00"));
        service.appliquerFranchise(casse.id(), franchise("120.00"));   // correction : pas encore facturée

        Facture facture = em.persist(
                new Facture("2026-0214", LocalDate.of(2026, 9, 5), gaec, YearMonth.of(2026, 8)));
        facture.ajouterFranchise(em.find(Intervention.class, casse.id()));

        assertThat(facture.totalHT()).isEqualByComparingTo("120.00");
        assertThat(service.detail(casse.id()).refacturee()).isTrue();
        assertThatThrownBy(() -> service.appliquerFranchise(casse.id(), franchise("200.00")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("déjà facturée");
    }
}
