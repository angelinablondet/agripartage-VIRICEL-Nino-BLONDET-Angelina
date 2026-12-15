package fr.lns.agripartage.bon;

import static org.assertj.core.api.Assertions.assertThat;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.materiel.MaterielRepository;
import fr.lns.agripartage.materiel.OutilAttele;
import fr.lns.agripartage.reservation.Reservation;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

/** Test de persistance exigé par le sujet (§3.4). */
@DataJpaTest   // démarre uniquement JPA + H2 ; chaque test est annulé (rollback) à la fin
class PersistanceTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private MaterielRepository materiels;

    @Test
    void enregistre_puis_relit_une_exploitation_deux_materiels_une_reservation_et_un_bon() {
        // 1. Préparer et enregistrer
        Exploitation gaec = em.persist(JeuDeDonnees.gaecDesTroisChenes());   // + Jean (cascade)
        Categorie moissonneuse = em.persist(JeuDeDonnees.moissonneuse());   // + tarifs (cascade)
        Categorie charrue = em.persist(JeuDeDonnees.charrue());
        Automoteur moi01 = em.persist(JeuDeDonnees.moi01(moissonneuse, gaec.getRepresentant()));
        em.persist(JeuDeDonnees.cha01(charrue, gaec.getRepresentant()));

        Reservation resa = new Reservation(moi01, gaec.getRepresentant(),
                LocalDateTime.of(2026, 8, 13, 7, 0), LocalDateTime.of(2026, 8, 14, 20, 0));
        resa.confirmer(List.of());
        em.persist(resa);

        BonDeTravail bon = new BonDeTravail("0412", LocalDate.of(2026, 8, 14), moi01,
                gaec.getRepresentant(), new BigDecimal("18.5"), "Coussac-Bonneval",
                new BigDecimal("2314.5"), new BigDecimal("2323.0"));
        bon.rattacher(resa);
        Long bonId = em.persist(bon).getId();

        // 2. Vider le cache JPA : la relecture vient VRAIMENT de la base
        em.flush();
        em.clear();

        // 3. Relire et vérifier
        List<Materiel> tous = materiels.findAll();   // requête polymorphe
        assertThat(tous).hasSize(2);
        assertThat(tous).hasAtLeastOneElementOfType(Automoteur.class)
                .hasAtLeastOneElementOfType(OutilAttele.class);

        BonDeTravail relu = em.find(BonDeTravail.class, bonId);
        assertThat(relu.getReservation()).isNotNull();
        assertThat(relu.getReservation().getBons()).hasSize(1);
        assertThat(relu.getCommune()).isEqualTo("Coussac-Bonneval");
        assertThat(relu.getChauffeur()).isNull();   // association facultative
        assertThat(relu.montantHT()).isEqualByComparingTo("2553.00");   // 18,5 × 138,00
    }
}
