package fr.lns.agripartage.commun;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI agripartageOpenApi() {
        return new OpenAPI().info(new Info()
                .title("AgriPartage API")
                .version("0.1.0")
                .description("Gestion du matériel partagé de la CUMA du Haut-Limousin"))
                // Bouton « Authorize » de Swagger UI : y coller le jeton renvoyé par /api/auth/connexion
                .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
