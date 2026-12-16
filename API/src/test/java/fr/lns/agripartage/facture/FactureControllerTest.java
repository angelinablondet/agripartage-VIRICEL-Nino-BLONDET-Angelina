package fr.lns.agripartage.facture;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FactureController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "GESTION")
class FactureControllerTest {

    private static final FactureDto FACTURE = new FactureDto("2026-0001", 1L, "GAEC des Trois Chênes",
            "2026-08", LocalDate.of(2026, 9, 5), LocalDate.of(2026, 10, 5), StatutFacture.EMISE,
            new BigDecimal("3104.50"), new BigDecimal("620.90"), new BigDecimal("3725.40"));

    private static FactureDetail detail(StatutFacture statut) {
        return new FactureDetail("2026-0001", 1L, "GAEC des Trois Chênes", "Jean Peyrat", "2026-08",
                LocalDate.of(2026, 9, 5), LocalDate.of(2026, 10, 5), statut,
                List.of(new LigneFacture("BON", "0405", LocalDate.of(2026, 8, 12), "TEL-02 Télescopique",
                        new BigDecimal("6"), "HEURE", new BigDecimal("23.00"), new BigDecimal("138.00"))),
                new BigDecimal("3104.50"), new BigDecimal("620.90"), new BigDecimal("3725.40"));
    }

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private FactureService service;

    @Test
    void generer_renvoie_201_et_la_liste_des_factures_creees() throws Exception {
        given(service.generer(YearMonth.of(2026, 8))).willReturn(List.of(FACTURE));

        mvc.perform(post("/api/factures/generer").param("mois", "2026-08"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].numero").value("2026-0001"))
                .andExpect(jsonPath("$[0].exploitation").value("GAEC des Trois Chênes"))
                .andExpect(jsonPath("$[0].totalHT").value(3104.50))
                .andExpect(jsonPath("$[0].tva").value(620.90))
                .andExpect(jsonPath("$[0].totalTTC").value(3725.40))
                .andExpect(jsonPath("$[0].echeance").value("2026-10-05"));
    }

    @Test
    void une_deuxieme_generation_renvoie_201_et_une_liste_vide() throws Exception {
        given(service.generer(YearMonth.of(2026, 8))).willReturn(List.of());

        mvc.perform(post("/api/factures/generer").param("mois", "2026-08"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void un_mois_mal_forme_renvoie_400() throws Exception {
        mvc.perform(post("/api/factures/generer").param("mois", "aout-2026"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void lister_les_factures() throws Exception {
        given(service.lister(1L, StatutFacture.EMISE)).willReturn(List.of(FACTURE));

        mvc.perform(get("/api/factures").param("exploitation", "1").param("statut", "EMISE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].statut").value("EMISE"));
    }

    @Test
    void detail_renvoie_200_puis_404() throws Exception {
        given(service.detail("2026-0001")).willReturn(detail(StatutFacture.EMISE));
        given(service.detail("2026-9999")).willThrow(new RessourceIntrouvableException("Facture", "2026-9999"));

        mvc.perform(get("/api/factures/2026-0001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.representant").value("Jean Peyrat"))
                .andExpect(jsonPath("$.lignes[0].montantHT").value(138.00));
        mvc.perform(get("/api/factures/2026-9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Facture 2026-9999 introuvable"));
    }

    @Test
    void payer_renvoie_200_puis_409_si_deja_payee() throws Exception {
        given(service.payer("2026-0001")).willReturn(detail(StatutFacture.PAYEE));
        given(service.payer("2026-0002")).willThrow(new IllegalStateException("La facture 2026-0002 est déjà payée"));

        mvc.perform(post("/api/factures/2026-0001/payer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("PAYEE"));
        mvc.perform(post("/api/factures/2026-0002/payer")).andExpect(status().isConflict());
    }
}
