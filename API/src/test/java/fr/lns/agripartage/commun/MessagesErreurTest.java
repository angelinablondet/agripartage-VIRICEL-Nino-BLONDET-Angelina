package fr.lns.agripartage.commun;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.lns.agripartage.materiel.MaterielController;
import fr.lns.agripartage.materiel.MaterielService;
import fr.lns.agripartage.quota.QuotaController;
import fr.lns.agripartage.quota.QuotaService;
import fr.lns.agripartage.salarie.SalarieController;
import fr.lns.agripartage.salarie.SalarieService;
import fr.lns.agripartage.securite.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Toute erreur 400 explique le problème, en français : le site affiche le champ « detail » tel quel. */
@WebMvcTest({SalarieController.class, QuotaController.class, MaterielController.class})
@Import({LangueConfig.class, SecurityConfig.class})
@WithMockUser(roles = "GESTION")
class MessagesErreurTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SalarieService salaries;

    @MockitoBean
    private QuotaService quotas;

    @MockitoBean
    private MaterielService materiels;

    @Test
    void la_validation_repond_en_francais_meme_a_un_client_anglais() throws Exception {
        mvc.perform(patch("/api/salaries/1/taux-horaire").header("Accept-Language", "en")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tauxHoraire\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("tauxHoraire : doit être supérieur à 0"));
    }

    @Test
    void un_json_illisible_est_explique_sans_detail_technique() throws Exception {
        mvc.perform(patch("/api/salaries/1/taux-horaire")
                        .contentType(MediaType.APPLICATION_JSON).content("{oups"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requête invalide"))
                .andExpect(jsonPath("$.detail").value(containsString("illisible")))
                .andExpect(jsonPath("$.detail").value(not(containsString("oups"))));
    }

    @Test
    void un_parametre_oublie_est_nomme() throws Exception {
        mvc.perform(get("/api/quotas/depasses"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("annee : paramètre obligatoire"));
    }

    @Test
    void une_valeur_impossible_dans_l_adresse_est_signalee() throws Exception {
        mvc.perform(get("/api/quotas/depasses").param("annee", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("annee : valeur incorrecte"));
        mvc.perform(get("/api/materiels").param("etat", "PERDU"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("etat : valeur incorrecte"));
    }
}
