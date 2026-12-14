package fr.lns.agripartage.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.model.Salarie;
import fr.lns.agripartage.model.enums.Poste;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class SalarieRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private SalarieRepository salaries;

    @Test
    void enregistre_puis_relit_un_salarie() {
        Long id = salaries.save(JeuDeDonnees.thomasBrousse()).getId();
        em.flush();
        em.clear();

        Salarie relu = salaries.findById(id).orElseThrow();
        assertThat(relu.getMatricule()).isEqualTo("S02");
        assertThat(relu.getPoste()).isEqualTo(Poste.CHAUFFEUR_MECANICIEN);
        assertThat(relu.getTauxHoraire()).isEqualByComparingTo("31.00");
        assertThat(salaries.existsByMatricule("S02")).isTrue();
    }

    @Test
    void la_base_refuse_deux_salaries_avec_le_meme_matricule() {
        salaries.saveAndFlush(JeuDeDonnees.thomasBrousse());
        Salarie homonyme = new Salarie("S02", "Autre", "Personne", LocalDate.of(2020, 1, 1),
                Poste.MECANICIEN_ATELIER, new BigDecimal("28.00"));
        assertThatThrownBy(() -> salaries.saveAndFlush(homonyme))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
