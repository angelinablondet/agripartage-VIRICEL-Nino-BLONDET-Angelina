package fr.lns.agripartage.categorie;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.securite.SecurityConfig;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CategorieController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "GESTION")
class CategorieControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CategorieService service;

    @Test
    void creer_une_categorie_renvoie_201_et_son_adresse() throws Exception {
        given(service.creer(any())).willReturn(
                new CategorieDto(1L, "Moissonneuse", UniteFacturation.HECTARE, null));

        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"libelle":"Moissonneuse","unite":"HECTARE"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/categories/1"))
                .andExpect(jsonPath("$.unite").value("HECTARE"));
    }

    @Test
    void une_unite_inconnue_renvoie_400() throws Exception {
        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"libelle":"Moissonneuse","unite":"TONNE"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ajouter_un_tarif_renvoie_201() throws Exception {
        given(service.ajouterTarif(eq(1L), any())).willReturn(
                new TarifDto(2026, new BigDecimal("138.00"), new BigDecimal("15.00")));

        mvc.perform(post("/api/categories/1/tarifs").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"annee":2026,"prixUnitaireHT":138.00,"tauxMajoration":15.00}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.prixUnitaireHT").value(138.00));
    }

    @Test
    void un_second_tarif_pour_la_meme_annee_renvoie_409() throws Exception {
        given(service.ajouterTarif(eq(1L), any())).willThrow(
                new IllegalStateException("Le tarif 2026 de Moissonneuse existe déjà"));

        mvc.perform(post("/api/categories/1/tarifs").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"annee":2026,"prixUnitaireHT":140.00,"tauxMajoration":15.00}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Le tarif 2026 de Moissonneuse existe déjà"));
    }

    @Test
    void un_prix_negatif_est_refuse_avant_d_atteindre_le_service() throws Exception {
        mvc.perform(post("/api/categories/1/tarifs").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"annee":2026,"prixUnitaireHT":-5,"tauxMajoration":0}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("prixUnitaireHT")));
    }

    @Test
    void l_historique_d_une_categorie_inconnue_renvoie_404() throws Exception {
        given(service.historique(99L)).willThrow(new RessourceIntrouvableException("Catégorie", 99L));

        mvc.perform(get("/api/categories/99/tarifs"))
                .andExpect(status().isNotFound());
    }
}
