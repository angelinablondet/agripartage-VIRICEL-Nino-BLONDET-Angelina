package fr.lns.agripartage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée de l'API AgriPartage (CUMA du Haut-Limousin).
 */
@SpringBootApplication
public class AgripartageApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgripartageApplication.class, args);
    }
}
