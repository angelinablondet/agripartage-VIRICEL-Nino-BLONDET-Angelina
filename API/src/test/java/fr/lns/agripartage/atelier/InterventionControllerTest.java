package fr.lns.agripartage.atelier;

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
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(InterventionController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "GESTION")
class InterventionControllerTest {

    private static final String FICHE = """
            {"numero":"A-2026-087","date":"2026-08-16","type":"REPARATION_PANNE","dureeHeures":3.5,
             "description":"Courroie du batteur","materielId":1,"intervenantId":2}""";

    private static final InterventionDto CREEE = new InterventionDto(1L, "A-2026-087", LocalDate.of(2026, 8, 16),
            TypeIntervention.REPARATION_PANNE, new BigDecimal("3.5"), "Courroie du batteur", 1L, "MOI-01",
            2L, "Kévin Faure", List.of(), BigDecimal.ZERO, null, null, null, false);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private InterventionService service;

    @Test
    void creer_une_intervention_renvoie_201_et_son_adresse() throws Exception {
        given(service.creer(any())).willReturn(CREEE);

        mvc.perform(post("/api/interventions").contentType(MediaType.APPLICATION_JSON).content(FICHE))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/interventions/1"))
                .andExpect(jsonPath("$.numeroInventaire").value("MOI-01"));
    }

    @Test
    void un_numero_mal_forme_renvoie_400() throws Exception {
        mvc.perform(post("/api/interventions").contentType(MediaType.APPLICATION_JSON)
                        .content(FICHE.replace("A-2026-087", "87")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("numero")));
    }

    @Test
    void une_casse_sans_bon_renvoie_400() throws Exception {
        given(service.creer(any())).willThrow(new IllegalArgumentException(
                "Une réparation après casse doit indiquer son bon de travail d'origine"));

        mvc.perform(post("/api/interventions").contentType(MediaType.APPLICATION_JSON)
                        .content(FICHE.replace("REPARATION_PANNE", "REPARATION_CASSE")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void appliquer_une_franchise_renvoie_200() throws Exception {
        given(service.appliquerFranchise(1L, new Franchise(new BigDecimal("150.00"))))
                .willReturn(new InterventionDto(1L, "A-2026-087", LocalDate.of(2026, 8, 16),
                        TypeIntervention.REPARATION_CASSE, new BigDecimal("3.5"), null, 1L, "MOI-01",
                        2L, "Kévin Faure", List.of(), BigDecimal.ZERO, 5L, "0412", new BigDecimal("150.00"), false));

        mvc.perform(post("/api/interventions/1/franchise").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"montant\":150.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bonOrigine").value("0412"))
                .andExpect(jsonPath("$.montantFranchise").value(150.00));
    }

    @Test
    void une_franchise_nulle_ou_absente_renvoie_400() throws Exception {
        mvc.perform(post("/api/interventions/1/franchise").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"montant\":0}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/interventions/1/franchise").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void une_franchise_hors_casse_renvoie_409() throws Exception {
        given(service.appliquerFranchise(eq(1L), any())).willThrow(
                new IllegalStateException("Seule une réparation après casse peut avoir une franchise"));

        mvc.perform(post("/api/interventions/1/franchise").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"montant\":150.00}"))
                .andExpect(status().isConflict());
    }

    @Test
    void ajouter_une_piece_renvoie_201_avec_le_cout() throws Exception {
        PieceUtiliseeDto ligne = new PieceUtiliseeDto(1L, "84455012", "Courroie", 1,
                new BigDecimal("186.40"), new BigDecimal("186.40"));
        given(service.utiliserPiece(eq(1L), any())).willReturn(new InterventionDto(1L, "A-2026-087",
                LocalDate.of(2026, 8, 16), TypeIntervention.REPARATION_PANNE, new BigDecimal("3.5"), null,
                1L, "MOI-01", 2L, "Kévin Faure", List.of(ligne), new BigDecimal("186.40"),
                null, null, null, false));

        mvc.perform(post("/api/interventions/1/pieces").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pieceId\":1,\"quantite\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pieces[0].referenceFournisseur").value("84455012"))
                .andExpect(jsonPath("$.coutPieces").value(186.40));
    }

    @Test
    void un_stock_insuffisant_renvoie_409() throws Exception {
        given(service.utiliserPiece(eq(1L), any()))
                .willThrow(new IllegalStateException("Stock insuffisant pour 84455012 : 0 en stock, 1 demandé(s)"));

        mvc.perform(post("/api/interventions/1/pieces").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pieceId\":1,\"quantite\":1}"))
                .andExpect(status().isConflict());
    }

    @Test
    void le_cout_d_entretien_annuel_renvoie_200() throws Exception {
        given(service.coutEntretien(1L, 2026))
                .willReturn(new CoutEntretienDto(1L, "MOI-01", 2026, new BigDecimal("206.00")));

        mvc.perform(get("/api/materiels/1/cout-entretien").param("annee", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cout").value(206.00));
    }

    @Test
    void une_intervention_inconnue_renvoie_404() throws Exception {
        given(service.detail(99L)).willThrow(new RessourceIntrouvableException("Intervention", 99L));

        mvc.perform(get("/api/interventions/99")).andExpect(status().isNotFound());
    }
}
