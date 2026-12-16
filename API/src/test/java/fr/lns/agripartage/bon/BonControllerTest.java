package fr.lns.agripartage.bon;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.lns.agripartage.categorie.UniteFacturation;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.securite.SecurityConfig;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BonController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "GESTION")
class BonControllerTest {

    private static final BonDetail BON_0412 = new BonDetail(1L, "0412", LocalDate.of(2026, 8, 14),
            1L, "MOI-01", UniteFacturation.HECTARE, 1L, "Jean Peyrat", 1L, new BigDecimal("18.5"),
            "Coussac-Bonneval", null, new BigDecimal("2314.5"), new BigDecimal("2323.0"),
            1L, "Thomas Brousse", new BigDecimal("8.5"), new BigDecimal("31.00"), false,
            new BigDecimal("2816.50"));

    private static final String JSON_0412 = """
            {"numero":"0412","date":"2026-08-14","materielId":1,"redacteurId":1,"reservationId":1,
             "quantite":18.5,"commune":"Coussac-Bonneval","compteurDepart":2314.5,
             "compteurRetour":2323.0,"chauffeurId":1,"heuresChauffeur":8.5}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BonService service;

    @Test
    void saisir_le_bon_0412_renvoie_201_avec_le_montant() throws Exception {
        given(service.saisir(any())).willReturn(BON_0412);

        mvc.perform(post("/api/bons").contentType(MediaType.APPLICATION_JSON).content(JSON_0412))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/bons/1"))
                .andExpect(jsonPath("$.numero").value("0412"))
                .andExpect(jsonPath("$.montantHT").value(2816.50));
    }

    @Test
    void un_bon_sans_quantite_renvoie_400() throws Exception {
        mvc.perform(post("/api/bons").contentType(MediaType.APPLICATION_JSON).content("""
                        {"numero":"0412","date":"2026-08-14","materielId":1,"redacteurId":1,
                         "commune":"Coussac-Bonneval"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("quantite")));
    }

    @Test
    void un_compteur_de_retour_inferieur_renvoie_400_avec_le_detail() throws Exception {
        given(service.saisir(any())).willThrow(
                new IllegalArgumentException("Le compteur de retour est inférieur au départ"));

        mvc.perform(post("/api/bons").contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_0412.replace("2323.0", "2300.0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Le compteur de retour est inférieur au départ"));
    }

    @Test
    void un_numero_deja_utilise_renvoie_409() throws Exception {
        given(service.saisir(any())).willThrow(new IllegalStateException("Le bon 0412 existe déjà"));

        mvc.perform(post("/api/bons").contentType(MediaType.APPLICATION_JSON).content(JSON_0412))
                .andExpect(status().isConflict());
    }

    @Test
    void un_materiel_inconnu_renvoie_404() throws Exception {
        given(service.saisir(any())).willThrow(new RessourceIntrouvableException("Matériel", 1L));

        mvc.perform(post("/api/bons").contentType(MediaType.APPLICATION_JSON).content(JSON_0412))
                .andExpect(status().isNotFound());
    }

    @Test
    void detail_renvoie_200_puis_404() throws Exception {
        given(service.detail(1L)).willReturn(BON_0412);
        given(service.detail(42L)).willThrow(new RessourceIntrouvableException("Bon de travail", 42L));

        mvc.perform(get("/api/bons/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.montantHT").value(2816.50))
                .andExpect(jsonPath("$.unite").value("HECTARE"));
        mvc.perform(get("/api/bons/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Bon de travail 42 introuvable"));
    }

    @Test
    void lister_les_bons_d_une_exploitation_sur_un_mois() throws Exception {
        given(service.lister(eq(1L), eq(YearMonth.of(2026, 8)))).willReturn(List.of(BON_0412));

        mvc.perform(get("/api/bons").param("exploitation", "1").param("mois", "2026-08"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].numero").value("0412"));
    }

    @Test
    void corriger_renvoie_200_et_409_si_le_bon_est_facture() throws Exception {
        given(service.corriger(eq(1L), any())).willReturn(BON_0412);
        given(service.corriger(eq(2L), any())).willThrow(
                new IllegalStateException("Le bon 0412 est déjà facturé : correction impossible"));
        String corps = """
                {"quantite":20,"commune":"Bessines","compteurDepart":2314.5,"compteurRetour":2325.0}""";

        mvc.perform(put("/api/bons/1").contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isOk());
        mvc.perform(put("/api/bons/2").contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isConflict());
    }
}
