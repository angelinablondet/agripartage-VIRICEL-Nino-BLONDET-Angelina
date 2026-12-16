package fr.lns.agripartage.materiel;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.securite.SecurityConfig;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({MaterielController.class, AutomoteurController.class, OutilAtteleController.class})
@Import(SecurityConfig.class)
@WithMockUser(roles = "GESTION")
class MaterielControllerTest {

    private static final MaterielDetail MOI01 = new MaterielDetail(1L, "AUTOMOTEUR", "MOI-01",
            "Moissonneuse-batteuse", "New Holland", "CX5.80", null, null, EtatMateriel.DISPONIBLE,
            1L, "Moissonneuse", 1L, "Jean Peyrat", 258, new BigDecimal("2314.5"), null, null, null);

    private static final MaterielDetail CHA01 = new MaterielDetail(2L, "OUTIL_ATTELE", "CHA-01",
            "Charrue 4 corps", "Kuhn", "Multi-Master", null, null, EtatMateriel.DISPONIBLE,
            3L, "Charrue 4 corps", 1L, "Jean Peyrat", null, null, null, new BigDecimal("1.80"), 150);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MaterielService service;

    @Test
    void creer_un_automoteur_renvoie_201_et_la_location() throws Exception {
        given(service.creerAutomoteur(any())).willReturn(MOI01);

        mvc.perform(post("/api/automoteurs").contentType(MediaType.APPLICATION_JSON).content("""
                        {"numeroInventaire":"MOI-01","designation":"Moissonneuse-batteuse",
                         "marque":"New Holland","modele":"CX5.80","puissanceCh":258,
                         "compteurHoraire":2314.5,"categorieId":1,"responsableId":1}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/materiels/1"))
                .andExpect(jsonPath("$.famille").value("AUTOMOTEUR"))
                .andExpect(jsonPath("$.compteurHoraire").value(2314.5))
                .andExpect(jsonPath("$.largeurTravailM").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void un_automoteur_sans_categorie_renvoie_400() throws Exception {
        mvc.perform(post("/api/automoteurs").contentType(MediaType.APPLICATION_JSON).content("""
                        {"numeroInventaire":"MOI-01","designation":"Moissonneuse-batteuse",
                         "puissanceCh":258,"compteurHoraire":2314.5,"responsableId":1}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("categorieId")));
    }

    @Test
    void une_puissance_negative_renvoie_400() throws Exception {
        mvc.perform(post("/api/automoteurs").contentType(MediaType.APPLICATION_JSON).content("""
                        {"numeroInventaire":"MOI-01","designation":"Moissonneuse-batteuse",
                         "puissanceCh":-5,"compteurHoraire":2314.5,"categorieId":1,"responsableId":1}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("puissanceCh")));
    }

    @Test
    void creer_un_outil_attele_renvoie_201() throws Exception {
        given(service.creerOutilAttele(any())).willReturn(CHA01);

        mvc.perform(post("/api/outils-atteles").contentType(MediaType.APPLICATION_JSON).content("""
                        {"numeroInventaire":"CHA-01","designation":"Charrue 4 corps","marque":"Kuhn",
                         "modele":"Multi-Master","largeurTravailM":1.80,"puissanceMiniTracteurCh":150,
                         "categorieId":3,"responsableId":1}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/materiels/2"))
                .andExpect(jsonPath("$.famille").value("OUTIL_ATTELE"))
                .andExpect(jsonPath("$.puissanceMiniTracteurCh").value(150));
    }

    @Test
    void un_numero_d_inventaire_deja_utilise_renvoie_409() throws Exception {
        given(service.creerOutilAttele(any()))
                .willThrow(new IllegalStateException("Le numéro d'inventaire CHA-01 est déjà utilisé"));

        mvc.perform(post("/api/outils-atteles").contentType(MediaType.APPLICATION_JSON).content("""
                        {"numeroInventaire":"CHA-01","designation":"Charrue 4 corps",
                         "largeurTravailM":1.80,"puissanceMiniTracteurCh":150,
                         "categorieId":3,"responsableId":1}"""))
                .andExpect(status().isConflict());
    }

    @Test
    void lister_renvoie_les_deux_familles() throws Exception {
        given(service.lister(null)).willReturn(List.of(CHA01, MOI01));

        mvc.perform(get("/api/materiels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].famille").value("OUTIL_ATTELE"))
                .andExpect(jsonPath("$[1].famille").value("AUTOMOTEUR"));
    }

    @Test
    void lister_avec_le_filtre_etat() throws Exception {
        given(service.lister(EtatMateriel.DISPONIBLE)).willReturn(List.of(MOI01));

        mvc.perform(get("/api/materiels").param("etat", "DISPONIBLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void un_materiel_inconnu_renvoie_404() throws Exception {
        given(service.detail(42L)).willThrow(new RessourceIntrouvableException("Matériel", 42L));

        mvc.perform(get("/api/materiels/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Matériel 42 introuvable"));
    }

    @Test
    void changer_l_etat_renvoie_200() throws Exception {
        given(service.changerEtat(eq(1L), eq(EtatMateriel.EN_PANNE))).willReturn(MOI01);

        mvc.perform(patch("/api/materiels/1/etat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etat\":\"EN_PANNE\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void changer_l_etat_d_un_materiel_reforme_renvoie_409() throws Exception {
        given(service.changerEtat(eq(1L), any()))
                .willThrow(new IllegalStateException("Le matériel MOI-01 est réformé"));

        mvc.perform(patch("/api/materiels/1/etat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etat\":\"DISPONIBLE\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void un_etat_absent_renvoie_400() throws Exception {
        mvc.perform(patch("/api/materiels/1/etat").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changer_de_responsable_renvoie_200() throws Exception {
        given(service.changerResponsable(1L, 2L)).willReturn(MOI01);

        mvc.perform(put("/api/materiels/1/responsable/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroInventaire").value("MOI-01"));
    }
}
