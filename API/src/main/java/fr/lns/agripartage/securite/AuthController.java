package fr.lns.agripartage.securite;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record Connexion(@NotBlank String identifiant, @NotBlank String motDePasse) {

        /** Sans le mot de passe : un record l'afficherait dans les journaux. */
        @Override
        public String toString() {
            return "Connexion[identifiant=" + identifiant + "]";
        }
    }

    public record Jeton(String jeton) {
    }

    private final UtilisateurService service;

    public AuthController(UtilisateurService service) {
        this.service = service;
    }

    @PostMapping("/connexion")
    @SecurityRequirements   // Swagger : seule route de l'API sans jeton
    public Jeton connexion(@Valid @RequestBody Connexion demande) {
        return new Jeton(service.connecter(demande.identifiant(), demande.motDePasse()));
    }
}
