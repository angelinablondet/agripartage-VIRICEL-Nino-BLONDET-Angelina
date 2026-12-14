package fr.lns.agripartage.commun;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

class GestionErreursTest {

    private final GestionErreurs gestion = new GestionErreurs();   // simple objet Java

    @Test
    void une_ressource_introuvable_donne_404() {
        ProblemDetail pd = gestion.introuvable(new RessourceIntrouvableException("Exploitation", 42));
        assertThat(pd.getStatus()).isEqualTo(404);
        assertThat(pd.getDetail()).isEqualTo("Exploitation 42 introuvable");
    }

    @Test
    void une_action_impossible_donne_409() {
        ProblemDetail pd = gestion.actionImpossible(new IllegalStateException("Déjà annulée"));
        assertThat(pd.getStatus()).isEqualTo(409);
        assertThat(pd.getTitle()).isEqualTo("Action impossible");
    }
}
