package fr.lns.agripartage.atelier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.lns.agripartage.JeuDeDonnees;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PieceTest {

    @Test
    void reapprovisionner_augmente_le_stock() {
        Piece courroie = JeuDeDonnees.courroie84455012();   // 3 en stock
        courroie.reapprovisionner(2);
        assertThat(courroie.getQuantiteStock()).isEqualTo(5);
    }

    @Test
    void refuse_un_reapprovisionnement_nul_ou_negatif() {
        Piece courroie = JeuDeDonnees.courroie84455012();
        assertThatThrownBy(() -> courroie.reapprovisionner(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> courroie.reapprovisionner(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(courroie.getQuantiteStock()).isEqualTo(3);
    }

    @Test
    void le_stock_ne_devient_jamais_negatif() {
        Piece courroie = JeuDeDonnees.courroie84455012();
        assertThatThrownBy(() -> courroie.retirerDuStock(4))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Stock insuffisant");
        assertThat(courroie.getQuantiteStock()).isEqualTo(3);
    }

    @Test
    void refuse_un_prix_ou_un_stock_initial_negatif() {
        assertThatThrownBy(() -> new Piece("X1", "Filtre", new BigDecimal("-1"), 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Piece("X1", "Filtre", BigDecimal.TEN, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
