package fr.lns.agripartage.salarie;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.securite.SecurityConfig;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SalarieController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "GESTION")
class SalarieControllerTest {

    private static final SalarieDto THOMAS = new SalarieDto(1L, "S02", "Brousse", "Thomas",
            LocalDate.of(2017, 4, 3), Poste.CHAUFFEUR_MECANICIEN, new BigDecimal("31.00"), true);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SalarieService service;

    @Test
    void creer_un_salarie_renvoie_201() throws Exception {
        given(service.creer(any())).willReturn(THOMAS);

        mvc.perform(post("/api/salaries").contentType(MediaType.APPLICATION_JSON).content("""
                        {"matricule":"S02","nom":"Brousse","prenom":"Thomas","dateEmbauche":"2017-04-03",
                         "poste":"CHAUFFEUR_MECANICIEN","tauxHoraire":31.00}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/salaries/1"))
                .andExpect(jsonPath("$.peutConduire").value(true));
    }

    @Test
    void un_matricule_mal_forme_renvoie_400() throws Exception {
        mvc.perform(post("/api/salaries").contentType(MediaType.APPLICATION_JSON).content("""
                        {"matricule":"2","nom":"Brousse","prenom":"Thomas","dateEmbauche":"2017-04-03",
                         "poste":"CHAUFFEUR_MECANICIEN","tauxHoraire":31.00}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("matricule")));
    }

    @Test
    void un_matricule_deja_utilise_renvoie_409() throws Exception {
        given(service.creer(any())).willThrow(new IllegalStateException("Le matricule S02 est déjà utilisé"));

        mvc.perform(post("/api/salaries").contentType(MediaType.APPLICATION_JSON).content("""
                        {"matricule":"S02","nom":"Brousse","prenom":"Thomas","dateEmbauche":"2017-04-03",
                         "poste":"CHAUFFEUR_MECANICIEN","tauxHoraire":31.00}"""))
                .andExpect(status().isConflict());
    }

    @Test
    void modifier_le_taux_horaire_renvoie_200() throws Exception {
        given(service.modifierTauxHoraire(eq(1L), any())).willReturn(new SalarieDto(1L, "S02", "Brousse",
                "Thomas", LocalDate.of(2017, 4, 3), Poste.CHAUFFEUR_MECANICIEN, new BigDecimal("33.00"), true));

        mvc.perform(patch("/api/salaries/1/taux-horaire").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tauxHoraire\":33.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tauxHoraire").value(33.00));
    }

    @Test
    void un_taux_nul_renvoie_400() throws Exception {
        mvc.perform(patch("/api/salaries/1/taux-horaire").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tauxHoraire\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void un_salarie_inconnu_renvoie_404() throws Exception {
        given(service.modifierTauxHoraire(eq(99L), any())).willThrow(new RessourceIntrouvableException("Salarié", 99L));

        mvc.perform(patch("/api/salaries/99/taux-horaire").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tauxHoraire\":33.00}"))
                .andExpect(status().isNotFound());
    }
}
