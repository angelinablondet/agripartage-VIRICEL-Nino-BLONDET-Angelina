package fr.lns.agripartage;

import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.model.Salarie;
import fr.lns.agripartage.model.enums.FormeJuridique;
import fr.lns.agripartage.model.enums.Poste;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Fabrique les objets de l'annexe 2 du sujet pour les tests.
 * <p>
 * Chaque fiche y ajoute ses méthodes statiques : {@code gaecDesTroisChenes()} (F02),
 * {@code moissonneuse()} (F03), {@code moi01(...)} et {@code cha01(...)} (F04),
 * {@code thomasBrousse()} et {@code kevinFaure()} (F05)…
 */
public final class JeuDeDonnees {

    private JeuDeDonnees() {
        // classe utilitaire : pas d'instance
    }

    public static Exploitation gaecDesTroisChenes() {
        Agriculteur jean = new Agriculteur("Peyrat", "Jean", null, null);
        return new Exploitation(
                "81234567800019",
                "GAEC des Trois Chênes",
                FormeJuridique.GAEC,
                "Le Bourg, 87250 Bessines",
                LocalDate.of(2015, 3, 1),
                12,
                jean);
    }

    public static Exploitation earlMazaud() {
        Agriculteur mazaud = new Agriculteur("Mazaud", "Pierre", null, null);
        return new Exploitation(
                "82345678900012",
                "EARL Mazaud",
                FormeJuridique.EARL,
                "Mazaud, 87250 Bessines",
                LocalDate.of(2018, 6, 15),
                8,
                mazaud);
    }

    // ----- F05 : salariés de la CUMA (documents C et D) -----

    public static Salarie thomasBrousse() {
        return new Salarie("S02", "Brousse", "Thomas", LocalDate.of(2017, 4, 3),
                Poste.CHAUFFEUR_MECANICIEN, new BigDecimal("31.00"));
    }

    public static Salarie kevinFaure() {
        return new Salarie("S03", "Faure", "Kévin", LocalDate.of(2022, 1, 10),
                Poste.MECANICIEN_ATELIER, new BigDecimal("29.00"));
    }
}
