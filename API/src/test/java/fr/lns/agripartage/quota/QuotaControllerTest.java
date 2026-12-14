package fr.lns.agripartage.quota;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(QuotaController.class)
class QuotaControllerTest {

    private static final QuotaDto MOISSON_2026 =
            new QuotaDto(1L, 1L, "Moissonneuse", 2026, new BigDecimal("20.00"));
    private static final String CORPS = """
            {"categorieId":1,"annee":2026,"heuresPrevues":20}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private QuotaService service;

    @Test
    void definir_un_quota_renvoie_201() throws Exception {
        given(service.definir(eq(1L), any())).willReturn(MOISSON_2026);

        mvc.perform(post("/api/exploitations/1/quotas").contentType(MediaType.APPLICATION_JSON).content(CORPS))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categorie").value("Moissonneuse"))
                .andExpect(jsonPath("$.heuresPrevues").value(20.00));
    }

    @Test
    void des_heures_nulles_renvoient_400() throws Exception {
        mvc.perform(post("/api/exploitations/1/quotas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categorieId\":1,\"annee\":2026,\"heuresPrevues\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("heuresPrevues")));
    }

    @Test
    void une_categorie_absente_renvoie_400() throws Exception {
        mvc.perform(post("/api/exploitations/1/quotas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"annee\":2026,\"heuresPrevues\":20}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void une_annee_anterieure_a_l_adhesion_renvoie_400() throws Exception {
        given(service.definir(eq(1L), any()))
                .willThrow(new IllegalArgumentException("L'année 2014 est antérieure à l'adhésion (2015)"));

        mvc.perform(post("/api/exploitations/1/quotas").contentType(MediaType.APPLICATION_JSON).content(CORPS))
                .andExpect(status().isBadRequest());
    }

    @Test
    void un_quota_en_double_renvoie_409() throws Exception {
        given(service.definir(eq(1L), any()))
                .willThrow(new IllegalStateException("Un quota 2026 existe déjà pour la catégorie Moissonneuse"));

        mvc.perform(post("/api/exploitations/1/quotas").contentType(MediaType.APPLICATION_JSON).content(CORPS))
                .andExpect(status().isConflict());
    }

    @Test
    void une_exploitation_inconnue_renvoie_404() throws Exception {
        given(service.definir(eq(99L), any())).willThrow(new RessourceIntrouvableException("Exploitation", 99L));

        mvc.perform(post("/api/exploitations/99/quotas").contentType(MediaType.APPLICATION_JSON).content(CORPS))
                .andExpect(status().isNotFound());
    }

    @Test
    void lister_les_quotas_d_une_annee() throws Exception {
        given(service.lister(1L, 2026)).willReturn(List.of(MOISSON_2026));

        mvc.perform(get("/api/exploitations/1/quotas").param("annee", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].annee").value(2026))
                .andExpect(jsonPath("$[0].categorieId").value(1));
    }
}
