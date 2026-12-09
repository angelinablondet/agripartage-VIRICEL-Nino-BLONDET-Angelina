package fr.lns.agripartage.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI agripartageOpenApi() {
        return new OpenAPI().info(new Info()
                .title("AgriPartage API")
                .version("0.1.0")
                .description("Gestion du matériel partagé de la CUMA du Haut-Limousin"));
    }
}
