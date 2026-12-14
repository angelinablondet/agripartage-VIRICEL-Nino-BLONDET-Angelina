package fr.lns.agripartage.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.model.Categorie;
import fr.lns.agripartage.model.enums.UniteFacturation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class CategorieRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private CategorieRepository categories;

    @Test
    void enregistre_la_categorie_et_ses_tarifs_par_cascade_puis_les_relit() {
        Long id = categories.save(JeuDeDonnees.moissonneuse()).getId();
        em.flush();
        em.clear();   // la relecture vient vraiment de la base

        Categorie relue = categories.findByLibelle("Moissonneuse").orElseThrow();
        assertThat(relue.getId()).isEqualTo(id);
        assertThat(relue.getUnite()).isEqualTo(UniteFacturation.HECTARE);
        assertThat(relue.getTarifs()).hasSize(2);
        assertThat(relue.tarifPour(2026).getPrixUnitaireHT()).isEqualByComparingTo("138.00");
    }

    @Test
    void la_base_refuse_deux_categories_de_meme_libelle() {
        categories.saveAndFlush(new Categorie("Bétaillère", UniteFacturation.JOUR));
        assertThatThrownBy(() -> categories.saveAndFlush(new Categorie("Bétaillère", UniteFacturation.JOUR)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void la_base_refuse_deux_tarifs_pour_la_meme_categorie_et_la_meme_annee() {
        Long id = categories.saveAndFlush(JeuDeDonnees.moissonneuse()).getId();
        // On contourne volontairement l'entité : c'est la contrainte unique (categorie_id, annee) qui doit bloquer.
        assertThatThrownBy(() -> em.getEntityManager()
                .createNativeQuery("insert into tarif (categorie_id, annee, prix_unitaireht, taux_majoration) "
                        + "values (?1, 2026, 140.00, 0)")
                .setParameter(1, id)
                .executeUpdate())
                .hasRootCauseInstanceOf(java.sql.SQLIntegrityConstraintViolationException.class);
    }
}
