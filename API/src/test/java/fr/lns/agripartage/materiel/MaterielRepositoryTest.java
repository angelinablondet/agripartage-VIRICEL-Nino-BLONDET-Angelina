package fr.lns.agripartage.materiel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.model.Categorie;
import fr.lns.agripartage.model.enums.EtatMateriel;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class MaterielRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private MaterielRepository materiels;

    private Agriculteur jean;
    private Categorie moissonneuse;
    private Categorie charrue;

    @BeforeEach
    void preparer() {
        jean = em.persist(JeuDeDonnees.gaecDesTroisChenes()).getRepresentant();
        moissonneuse = em.persist(JeuDeDonnees.moissonneuse());
        charrue = em.persist(JeuDeDonnees.charrue());
    }

    @Test
    void enregistre_puis_relit_un_automoteur_avec_ses_attributs_propres() {
        Long id = materiels.save(JeuDeDonnees.moi01(moissonneuse, jean)).getId();
        em.flush();
        em.clear();

        Materiel relu = materiels.findById(id).orElseThrow();

        assertThat(relu).isInstanceOf(Automoteur.class);
        assertThat(relu.getNumeroInventaire()).isEqualTo("MOI-01");
        assertThat(relu.getEtat()).isEqualTo(EtatMateriel.DISPONIBLE);
        assertThat(relu.getPuissanceCh()).isEqualTo(258);
        assertThat(relu.getCompteurHoraire()).isEqualByComparingTo("2314.5");
        assertThat(relu.getLargeurTravailM()).isNull();
        assertThat(relu.getCategorie().getLibelle()).isEqualTo("Moissonneuse");
        assertThat(relu.getResponsable().getPrenom()).isEqualTo("Jean");
    }

    @Test
    void la_colonne_famille_distingue_les_deux_familles() {
        materiels.save(JeuDeDonnees.moi01(moissonneuse, jean));
        materiels.save(JeuDeDonnees.cha01(charrue, jean));
        em.flush();

        @SuppressWarnings("unchecked")
        List<String> familles = em.getEntityManager()
                .createNativeQuery("select famille from materiel order by numero_inventaire")
                .getResultList();

        assertThat(familles).containsExactly("OUTIL_ATTELE", "AUTOMOTEUR");   // CHA-01 puis MOI-01
    }

    @Test
    void la_requete_polymorphe_renvoie_les_deux_familles() {
        materiels.save(JeuDeDonnees.moi01(moissonneuse, jean));
        materiels.save(JeuDeDonnees.cha01(charrue, jean));
        em.flush();
        em.clear();

        List<Materiel> tous = materiels.findAll();

        assertThat(tous).hasSize(2);
        assertThat(tous).extracting(Materiel::aUnCompteurHoraire).containsExactlyInAnyOrder(true, false);
        assertThat(tous).hasOnlyElementsOfTypes(Automoteur.class, OutilAttele.class);
    }

    @Test
    void findByEtat_et_findByNumeroInventaire() {
        Automoteur moi01 = materiels.save(JeuDeDonnees.moi01(moissonneuse, jean));
        materiels.save(JeuDeDonnees.cha01(charrue, jean));
        moi01.changerEtat(EtatMateriel.EN_PANNE);
        em.flush();
        em.clear();

        assertThat(materiels.findByEtat(EtatMateriel.EN_PANNE))
                .extracting(Materiel::getNumeroInventaire).containsExactly("MOI-01");
        assertThat(materiels.findByEtat(EtatMateriel.DISPONIBLE))
                .extracting(Materiel::getNumeroInventaire).containsExactly("CHA-01");
        assertThat(materiels.findByNumeroInventaire("CHA-01")).isPresent();
        assertThat(materiels.findByNumeroInventaire("XXX-99")).isEmpty();
        assertThat(materiels.existsByNumeroInventaire("MOI-01")).isTrue();
    }

    @Test
    void un_agriculteur_peut_etre_responsable_de_plusieurs_materiels() {
        materiels.save(JeuDeDonnees.moi01(moissonneuse, jean));
        materiels.save(JeuDeDonnees.cha01(charrue, jean));
        em.flush();
        em.clear();

        assertThat(materiels.findAll())
                .extracting(m -> m.getResponsable().getPrenom()).containsOnly("Jean");
    }

    @Test
    void la_base_refuse_deux_materiels_avec_le_meme_numero_d_inventaire() {
        materiels.saveAndFlush(JeuDeDonnees.moi01(moissonneuse, jean));
        Automoteur doublon = new Automoteur("MOI-01", "Autre", null, null, null, null,
                moissonneuse, jean, 100, new BigDecimal("10.0"), null);
        assertThatThrownBy(() -> materiels.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}