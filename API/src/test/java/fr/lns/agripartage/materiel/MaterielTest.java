package fr.lns.agripartage.materiel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.model.Categorie;
import fr.lns.agripartage.model.enums.EtatMateriel;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MaterielTest {

    private Agriculteur jean;
    private Categorie moissonneuse;
    private Categorie charrue;
    private Automoteur moi01;
    private OutilAttele cha01;

    @BeforeEach
    void preparer() {
        jean = JeuDeDonnees.gaecDesTroisChenes().getRepresentant();
        moissonneuse = JeuDeDonnees.moissonneuse();
        charrue = JeuDeDonnees.charrue();
        moi01 = JeuDeDonnees.moi01(moissonneuse, jean);
        cha01 = JeuDeDonnees.cha01(charrue, jean);
    }

    // ---- les deux familles ----

    @Test
    void moi01_est_un_automoteur_disponible_avec_son_compteur() {
        assertThat(moi01.getNumeroInventaire()).isEqualTo("MOI-01");
        assertThat(moi01.getCompteurHoraire()).isEqualByComparingTo("2314.5");
        assertThat(moi01.getEtat()).isEqualTo(EtatMateriel.DISPONIBLE);
        assertThat(moi01.estDisponible()).isTrue();
        assertThat(moi01.getResponsable()).isSameAs(jean);
        assertThat(moi01.getCategorie()).isSameAs(moissonneuse);
    }

    @Test
    void le_polymorphisme_distingue_les_familles_sans_instanceof() {
        Materiel m1 = moi01;
        Materiel m2 = cha01;
        assertThat(m1.aUnCompteurHoraire()).isTrue();
        assertThat(m2.aUnCompteurHoraire()).isFalse();
        assertThat(m1.getFamille()).isEqualTo("AUTOMOTEUR");
        assertThat(m2.getFamille()).isEqualTo("OUTIL_ATTELE");
        // attributs de l'autre famille : nuls
        assertThat(m1.getLargeurTravailM()).isNull();
        assertThat(m2.getCompteurHoraire()).isNull();
        assertThat(m2.getLargeurTravailM()).isEqualByComparingTo("1.80");
    }

    // ---- compteur horaire ----

    @Test
    void le_compteur_horaire_ne_peut_pas_diminuer() {
        assertThatThrownBy(() -> moi01.mettreAJourCompteur(new BigDecimal("2300.0")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("diminuer");
        assertThat(moi01.getCompteurHoraire()).isEqualByComparingTo("2314.5");   // inchangé
    }

    @Test
    void le_compteur_horaire_peut_augmenter() {
        moi01.mettreAJourCompteur(new BigDecimal("2333.0"));
        assertThat(moi01.getCompteurHoraire()).isEqualByComparingTo("2333.0");
    }

    @Test
    void un_compteur_nul_est_refuse() {
        assertThatThrownBy(() -> moi01.mettreAJourCompteur(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---- état ----

    @Test
    void changer_l_etat_nominal() {
        moi01.changerEtat(EtatMateriel.EN_PANNE);
        assertThat(moi01.getEtat()).isEqualTo(EtatMateriel.EN_PANNE);
        assertThat(moi01.estDisponible()).isFalse();
        moi01.changerEtat(EtatMateriel.DISPONIBLE);
        assertThat(moi01.estDisponible()).isTrue();
    }

    @Test
    void un_materiel_reforme_ne_change_plus_d_etat() {
        moi01.changerEtat(EtatMateriel.REFORME);
        assertThatThrownBy(() -> moi01.changerEtat(EtatMateriel.DISPONIBLE))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MOI-01");
        assertThat(moi01.getEtat()).isEqualTo(EtatMateriel.REFORME);
    }

    @Test
    void un_etat_nul_est_refuse() {
        assertThatThrownBy(() -> cha01.changerEtat(null)).isInstanceOf(IllegalArgumentException.class);
    }

    // ---- responsable ----

    @Test
    void changer_de_responsable() {
        Agriculteur pierre = JeuDeDonnees.earlMazaud().getRepresentant();
        cha01.changerResponsable(pierre);
        assertThat(cha01.getResponsable()).isSameAs(pierre);
    }

    @Test
    void un_responsable_nul_est_refuse() {
        assertThatThrownBy(() -> cha01.changerResponsable(null)).isInstanceOf(IllegalArgumentException.class);
    }

    // ---- constructeurs : règles de validation ----

    @Test
    void une_puissance_negative_est_refusee() {
        assertThatThrownBy(() -> new Automoteur("TRA-01", "Tracteur", "John Deere", "6120",
                null, null, moissonneuse, jean, -120, new BigDecimal("100.0"), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("puissance");
        assertThatThrownBy(() -> new Automoteur("TRA-01", "Tracteur", "John Deere", "6120",
                null, null, moissonneuse, jean, 0, new BigDecimal("100.0"), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void un_compteur_initial_negatif_est_refuse() {
        assertThatThrownBy(() -> new Automoteur("TRA-01", "Tracteur", "John Deere", "6120",
                null, null, moissonneuse, jean, 120, new BigDecimal("-1"), null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void un_outil_exige_une_largeur_et_une_puissance_mini_positives() {
        assertThatThrownBy(() -> new OutilAttele("SEM-01", "Semoir", "Kuhn", "Espro",
                null, null, charrue, jean, BigDecimal.ZERO, 150))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OutilAttele("SEM-01", "Semoir", "Kuhn", "Espro",
                null, null, charrue, jean, new BigDecimal("3.00"), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void un_prix_d_achat_negatif_est_refuse() {
        assertThatThrownBy(() -> new OutilAttele("SEM-01", "Semoir", "Kuhn", "Espro",
                null, new BigDecimal("-5"), charrue, jean, new BigDecimal("3.00"), 150))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("prix");
    }

    @Test
    void numero_inventaire_categorie_et_responsable_sont_obligatoires() {
        assertThatThrownBy(() -> new OutilAttele(" ", "Semoir", null, null,
                null, null, charrue, jean, new BigDecimal("3.00"), 150))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OutilAttele("SEM-01", "Semoir", null, null,
                null, null, null, jean, new BigDecimal("3.00"), 150))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OutilAttele("SEM-01", "Semoir", null, null,
                null, null, charrue, null, new BigDecimal("3.00"), 150))
                .isInstanceOf(IllegalArgumentException.class);
    }
}