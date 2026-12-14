package fr.lns.agripartage.atelier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.salarie.Salarie;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class AtelierPersistanceTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private PieceRepository pieces;

    @Autowired
    private InterventionRepository interventions;

    private Automoteur moi01;
    private Salarie kevin;
    private Piece courroie;
    private Piece graisse;

    @BeforeEach
    void enregistrer_les_donnees() {
        Categorie moissonneuse = em.persist(JeuDeDonnees.moissonneuse());
        Exploitation gaec = em.persist(JeuDeDonnees.gaecDesTroisChenes());
        moi01 = em.persist(JeuDeDonnees.moi01(moissonneuse, gaec.getRepresentant()));
        kevin = em.persist(JeuDeDonnees.kevinFaure());
        courroie = pieces.save(JeuDeDonnees.courroie84455012());
        graisse = pieces.save(JeuDeDonnees.graisseGR400());
    }

    private Intervention ficheA2026087() {
        Intervention fiche = new Intervention("A-2026-087", LocalDate.of(2026, 8, 16),
                TypeIntervention.REPARATION_PANNE, new BigDecimal("3.5"), "Courroie du batteur", moi01, kevin);
        fiche.utiliserPiece(courroie, 1);
        fiche.utiliserPiece(graisse, 2);
        return interventions.save(fiche);
    }

    @Test
    void les_pieces_utilisees_et_le_stock_sont_enregistres_puis_relus() {
        Long id = ficheA2026087().getId();
        em.flush();
        em.clear();   // la relecture vient vraiment de la base

        Intervention relue = interventions.findById(id).orElseThrow();
        assertThat(relue.getPiecesUtilisees()).hasSize(2);
        assertThat(relue.coutPieces()).isEqualByComparingTo("206.00");
        assertThat(pieces.findById(courroie.getId()).orElseThrow().getQuantiteStock()).isEqualTo(2);

        Materiel materiel = em.find(Materiel.class, moi01.getId());
        assertThat(materiel.coutEntretien(2026)).isEqualByComparingTo("206.00");   // via Materiel.interventions
        assertThat(materiel.coutEntretien(2025)).isEqualByComparingTo("0");
    }

    @Test
    void la_base_refuse_deux_lignes_pour_la_meme_piece_dans_la_meme_intervention() {
        Long id = ficheA2026087().getId();
        em.flush();
        // On contourne volontairement l'entité : c'est la contrainte unique (intervention, pièce) qui doit bloquer.
        assertThatThrownBy(() -> em.getEntityManager()
                .createNativeQuery("insert into piece_utilisee (intervention_id, piece_id, quantite) values (?1, ?2, 1)")
                .setParameter(1, id)
                .setParameter(2, courroie.getId())
                .executeUpdate())
                .hasRootCauseInstanceOf(java.sql.SQLIntegrityConstraintViolationException.class);
    }

    @Test
    void la_base_refuse_deux_pieces_de_meme_reference() {
        assertThatThrownBy(() -> pieces.saveAndFlush(new Piece("84455012", "Doublon", BigDecimal.ONE, 0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void la_base_refuse_deux_interventions_de_meme_numero() {
        ficheA2026087();
        assertThatThrownBy(() -> interventions.saveAndFlush(new Intervention("A-2026-087", LocalDate.of(2026, 9, 1),
                TypeIntervention.ENTRETIEN_PREVENTIF, BigDecimal.ONE, "Doublon", moi01, kevin)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
