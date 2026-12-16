package fr.lns.agripartage.atelier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

@WebMvcTest(PieceController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "GESTION")
class PieceControllerTest {

    private static final String COURROIE = """
            {"referenceFournisseur":"84455012","libelle":"Courroie","prixUnitaire":186.40,"quantiteStock":3}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PieceService service;

    @Test
    void creer_une_piece_renvoie_201_et_son_adresse() throws Exception {
        given(service.creer(any())).willReturn(new PieceDto(1L, "84455012", "Courroie", new BigDecimal("186.40"), 3));

        mvc.perform(post("/api/pieces").contentType(MediaType.APPLICATION_JSON).content(COURROIE))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/pieces/1"))
                .andExpect(jsonPath("$.quantiteStock").value(3));
    }

    @Test
    void un_stock_initial_negatif_renvoie_400() throws Exception {
        mvc.perform(post("/api/pieces").contentType(MediaType.APPLICATION_JSON).content("""
                        {"referenceFournisseur":"X1","libelle":"Filtre","prixUnitaire":5,"quantiteStock":-1}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void une_reference_deja_utilisee_renvoie_409() throws Exception {
        given(service.creer(any())).willThrow(new IllegalStateException("La référence 84455012 existe déjà"));

        mvc.perform(post("/api/pieces").contentType(MediaType.APPLICATION_JSON).content(COURROIE))
                .andExpect(status().isConflict());
    }

    @Test
    void reapprovisionner_renvoie_200_avec_le_nouveau_stock() throws Exception {
        given(service.reapprovisionner(1L, 5)).willReturn(new PieceDto(1L, "84455012", "Courroie", new BigDecimal("186.40"), 8));

        mvc.perform(patch("/api/pieces/1/stock").contentType(MediaType.APPLICATION_JSON).content("{\"quantite\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantiteStock").value(8));
    }

    @Test
    void reapprovisionner_de_zero_renvoie_400() throws Exception {
        mvc.perform(patch("/api/pieces/1/stock").contentType(MediaType.APPLICATION_JSON).content("{\"quantite\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void une_piece_inconnue_renvoie_404() throws Exception {
        given(service.reapprovisionner(99L, 5)).willThrow(new RessourceIntrouvableException("Pièce", 99L));

        mvc.perform(patch("/api/pieces/99/stock").contentType(MediaType.APPLICATION_JSON).content("{\"quantite\":5}"))
                .andExpect(status().isNotFound());
    }
}
