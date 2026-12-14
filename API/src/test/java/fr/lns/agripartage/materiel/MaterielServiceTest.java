package fr.lns.agripartage.materiel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.model.Categorie;
import fr.lns.agripartage.model.enums.EtatMateriel;
import fr.lns.agripartage.service.RessourceIntrouvableException;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

/** Rejoue l'essai Swagger de la fiche F04 : MOI-01 (automoteur) et CHA-01 (outil attelé). */
@DataJpaTest
@Import(MaterielService.class)
class MaterielServiceTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private MaterielService service;

    private Agriculteur jean;
    private Categorie moissonneuse;
    private Categorie charrue;

    @BeforeEach
    void preparer() {
        jean = em.persist(JeuDeDonnees.gaecDesTroisChenes()).getRepresentant();
        moissonneuse = em.persist(JeuDeDonnees.moissonneuse());
        charrue = em.persist(JeuDeDonnees.charrue());
    }

    private AutomoteurCreation moi01() {
        return new AutomoteurCreation("MOI-01", "Moissonneuse-batteuse", "New Holland", "CX5.80",
                null, null, 258, new BigDecimal("2314.5"), null, moissonneuse.getId(), jean.getId());
    }

    private OutilAtteleCreation cha01() {
        return new OutilAtteleCreation("CHA-01", "Charrue 4 corps", "Kuhn", "Multi-Master",
                null, null, new BigDecimal("1.80"), 150, charrue.getId(), jean.getId());
    }

    @Test
    void creer_les_deux_familles_puis_les_lister() {
        MaterielDetail moi = service.creerAutomoteur(moi01());
        MaterielDetail cha = service.creerOutilAttele(cha01());

        assertThat(moi.famille()).isEqualTo("AUTOMOTEUR");
        assertThat(moi.etat()).isEqualTo(EtatMateriel.DISPONIBLE);
        assertThat(moi.compteurHoraire()).isEqualByComparingTo("2314.5");
        assertThat(moi.largeurTravailM()).isNull();
        assertThat(cha.famille()).isEqualTo("OUTIL_ATTELE");
        assertThat(cha.compteurHoraire()).isNull();
        assertThat(cha.largeurTravailM()).isEqualByComparingTo("1.80");
        assertThat(service.lister(null)).extracting(MaterielDetail::numeroInventaire)
                .containsExactly("CHA-01", "MOI-01");
    }

    @Test
    void changer_l_etat_et_filtrer_la_liste() {
        MaterielDetail moi = service.creerAutomoteur(moi01());
        service.creerOutilAttele(cha01());

        assertThat(service.changerEtat(moi.id(), EtatMateriel.EN_PANNE).etat()).isEqualTo(EtatMateriel.EN_PANNE);
        assertThat(service.lister(EtatMateriel.DISPONIBLE)).extracting(MaterielDetail::numeroInventaire)
                .containsExactly("CHA-01");
        assertThat(service.lister(EtatMateriel.EN_PANNE)).hasSize(1);
    }

    @Test
    void un_materiel_reforme_ne_peut_plus_changer_d_etat() {
        MaterielDetail moi = service.creerAutomoteur(moi01());
        service.changerEtat(moi.id(), EtatMateriel.REFORME);
        assertThatThrownBy(() -> service.changerEtat(moi.id(), EtatMateriel.DISPONIBLE))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void changer_de_responsable() {
        MaterielDetail cha = service.creerOutilAttele(cha01());
        Agriculteur pierre = em.persist(JeuDeDonnees.earlMazaud()).getRepresentant();

        MaterielDetail modifie = service.changerResponsable(cha.id(), pierre.getId());

        assertThat(modifie.responsableId()).isEqualTo(pierre.getId());
        assertThat(modifie.responsable()).isEqualTo("Pierre Mazaud");
    }

    @Test
    void un_numero_d_inventaire_deja_utilise_est_refuse() {
        service.creerAutomoteur(moi01());
        assertThatThrownBy(() -> service.creerAutomoteur(moi01()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("MOI-01");
    }

    @Test
    void categorie_ou_responsable_inconnu_donne_404() {
        AutomoteurCreation sansCategorie = new AutomoteurCreation("MOI-02", "Moissonneuse", null, null,
                null, null, 200, new BigDecimal("1.0"), null, 9999L, jean.getId());
        AutomoteurCreation sansResponsable = new AutomoteurCreation("MOI-03", "Moissonneuse", null, null,
                null, null, 200, new BigDecimal("1.0"), null, moissonneuse.getId(), 9999L);
        assertThatThrownBy(() -> service.creerAutomoteur(sansCategorie))
                .isInstanceOf(RessourceIntrouvableException.class).hasMessageContaining("Catégorie");
        assertThatThrownBy(() -> service.creerAutomoteur(sansResponsable))
                .isInstanceOf(RessourceIntrouvableException.class).hasMessageContaining("Agriculteur");
    }

    @Test
    void un_materiel_inconnu_donne_404() {
        assertThatThrownBy(() -> service.detail(9999L)).isInstanceOf(RessourceIntrouvableException.class);
    }
}