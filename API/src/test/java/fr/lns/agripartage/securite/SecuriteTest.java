package fr.lns.agripartage.securite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** L'application entière : connexion, vrai jeton et droits de chaque rôle. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecuriteTest {

    private static final String MOT_DE_PASSE = "mot-de-passe-de-test";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UtilisateurService utilisateurs;

    @Autowired
    private UtilisateurRepository depot;

    @Autowired
    private JwtEncoder encodeur;

    @BeforeEach
    void preparer() {
        utilisateurs.creer(new UtilisateurCreation("tresoriere", MOT_DE_PASSE, Role.GESTION, null));
        utilisateurs.creer(new UtilisateurCreation("kevin", MOT_DE_PASSE, Role.ATELIER, null));
    }

    private ResultActions connexion(String identifiant, String motDePasse) throws Exception {
        return mvc.perform(post("/api/auth/connexion").contentType(MediaType.APPLICATION_JSON)
                .content("{\"identifiant\":\"" + identifiant + "\",\"motDePasse\":\"" + motDePasse + "\"}"));
    }

    private String jetonDe(String identifiant) throws Exception {
        return JsonPath.read(connexion(identifiant, MOT_DE_PASSE).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.jeton");
    }

    @Test
    void le_jeton_de_connexion_ouvre_l_acces_selon_le_role() throws Exception {
        mvc.perform(get("/api/utilisateurs").header("Authorization", "Bearer " + jetonDe("tresoriere")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].identifiant").value("kevin"))
                .andExpect(jsonPath("$[0].motDePasseHache").doesNotExist());
        mvc.perform(get("/api/utilisateurs").header("Authorization", "Bearer " + jetonDe("kevin")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Votre rôle ne permet pas cette action"));
    }

    @Test
    void le_meme_refus_pour_un_compte_inconnu_et_un_mot_de_passe_faux() throws Exception {
        for (String identifiant : List.of("tresoriere", "inconnu")) {
            connexion(identifiant, "mauvais-mot-de-passe")
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value("Identifiant ou mot de passe incorrect"));
        }
    }

    @Test
    void sans_jeton_401_dans_le_format_commun_des_erreurs() throws Exception {
        mvc.perform(post("/api/factures/generer").param("mois", "2026-08"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.detail").value("Jeton absent, invalide ou expiré"));
    }

    @Test
    void un_jeton_modifie_ou_expire_est_refuse() throws Exception {
        String[] parties = jetonDe("kevin").split("\\.");
        String autreContenu = jetonDe("tresoriere").split("\\.")[1];
        Instant hier = Instant.now().minusSeconds(86_400);
        String expire = encodeur.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().subject("tresoriere").issuedAt(hier).expiresAt(hier.plusSeconds(7_200))
                        .claim("roles", List.of("GESTION")).build())).getTokenValue();

        for (String jeton : List.of(parties[0] + "." + autreContenu + "." + parties[2], expire, "nimporte-quoi")) {
            mvc.perform(get("/api/categories").header("Authorization", "Bearer " + jeton))
                    .andExpect(status().isUnauthorized());
        }
    }

    /** Pour chaque route : les rôles autorisés ; les autres doivent recevoir 403. */
    @ParameterizedTest(name = "{0} {1} : {2}")
    @CsvSource({
        "POST,  /api/exploitations,                GESTION",
        "POST,  /api/exploitations/9/membres,      GESTION",
        "POST,  /api/exploitations/9/quotas,       GESTION",
        "POST,  /api/categories,                   GESTION",
        "POST,  /api/categories/9/tarifs,          GESTION",
        "POST,  /api/automoteurs,                  GESTION",
        "POST,  /api/outils-atteles,               GESTION",
        "PUT,   /api/materiels/9/responsable/9,    GESTION",
        "POST,  /api/salaries,                     GESTION",
        "PATCH, /api/salaries/9/taux-horaire,      GESTION",
        "POST,  /api/factures/generer,             GESTION",
        "POST,  /api/factures/x/payer,             GESTION",
        "GET,   /api/utilisateurs,                 GESTION",
        "POST,  /api/utilisateurs,                 GESTION",
        "POST,  /api/interventions,                ATELIER GESTION",
        "POST,  /api/interventions/9/pieces,       ATELIER GESTION",
        "POST,  /api/interventions/9/franchise,    ATELIER GESTION",
        "POST,  /api/pieces,                       ATELIER GESTION",
        "PATCH, /api/pieces/9/stock,               ATELIER GESTION",
        "PATCH, /api/materiels/9/etat,             ATELIER GESTION",
        "POST,  /api/reservations,                 ADHERENT RESPONSABLE GESTION",
        "POST,  /api/reservations/9/annuler,       ADHERENT RESPONSABLE GESTION",
        "POST,  /api/reservations/9/confirmer,     RESPONSABLE",
        "POST,  /api/bons,                         ADHERENT RESPONSABLE GESTION",
        "PUT,   /api/bons/9,                       ADHERENT RESPONSABLE GESTION",
        "GET,   /api/factures/x,                   ADHERENT RESPONSABLE GESTION",
        "GET,   /api/reservations,                 ADHERENT RESPONSABLE ATELIER GESTION",
        "GET,   /api/materiels,                    ADHERENT RESPONSABLE ATELIER GESTION"
    })
    void chaque_route_est_reservee_aux_bons_roles(String methode, String url, String autorises) throws Exception {
        for (Role role : Role.values()) {
            int code = mvc.perform(request(HttpMethod.valueOf(methode), url)
                            .with(user("essai").roles(role.name()))
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andReturn().getResponse().getStatus();
            if (List.of(autorises.split(" ")).contains(role.name())) {
                assertThat(code).as("%s autorisé", role).isNotIn(401, 403, 500);
            } else {
                assertThat(code).as("%s refusé", role).isEqualTo(403);
            }
        }
        mvc.perform(request(HttpMethod.valueOf(methode), url)).andExpect(status().isUnauthorized());
    }

    @Test
    void seules_la_sante_et_la_description_openapi_sont_publiques() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
        mvc.perform(get("/api/categories")).andExpect(status().isUnauthorized());
        mvc.perform(get("/nimporte-quoi")).andExpect(status().isUnauthorized());
    }

    @Test
    void cors_accepte_swagger_et_refuse_une_origine_inconnue() throws Exception {
        mvc.perform(options("/api/categories").header("Origin", "http://localhost:8081")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8081"));
        mvc.perform(options("/api/categories").header("Origin", "http://pirate.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void creer_un_compte_hache_le_mot_de_passe_et_refuse_les_demandes_invalides() throws Exception {
        assertThat(depot.findByIdentifiant("kevin").orElseThrow().getMotDePasseHache())
                .startsWith("$2").doesNotContain(MOT_DE_PASSE);
        creerCompte("kevin", MOT_DE_PASSE, "ATELIER").andExpect(status().isConflict());
        creerCompte("jean", MOT_DE_PASSE, "ADHERENT").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Le rôle ADHERENT doit être relié à un agriculteur"));
        creerCompte("court", "azerty", "ATELIER").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(not(containsString("azerty"))));
        creerCompte("accents", "é".repeat(40), "ATELIER").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("trop long")));
    }

    private ResultActions creerCompte(String identifiant, String motDePasse, String role) throws Exception {
        return mvc.perform(post("/api/utilisateurs").with(user("essai").roles("GESTION"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"identifiant\":\"" + identifiant + "\",\"motDePasse\":\"" + motDePasse
                        + "\",\"role\":\"" + role + "\"}"));
    }

    @Test
    void le_premier_compte_n_est_cree_que_si_la_base_n_en_a_aucun() {
        new PremierCompte(depot, utilisateurs, "autre", MOT_DE_PASSE).run(null);
        assertThat(depot.existsByIdentifiant("autre")).isFalse();

        depot.deleteAll();
        new PremierCompte(depot, utilisateurs, "autre", "court").run(null);
        assertThat(depot.count()).isZero();
        new PremierCompte(depot, utilisateurs, "autre", MOT_DE_PASSE).run(null);
        assertThat(depot.findByIdentifiant("autre").orElseThrow().getRole()).isEqualTo(Role.GESTION);
    }
}
