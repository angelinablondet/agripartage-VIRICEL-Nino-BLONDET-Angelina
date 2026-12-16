package fr.lns.agripartage;

import fr.lns.agripartage.atelier.Piece;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.materiel.Automoteur;
import fr.lns.agripartage.materiel.OutilAttele;
import fr.lns.agripartage.categorie.Categorie;
import fr.lns.agripartage.salarie.Salarie;
import fr.lns.agripartage.exploitation.FormeJuridique;
import fr.lns.agripartage.salarie.Poste;
import fr.lns.agripartage.categorie.UniteFacturation;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Fabrique les objets de l'annexe 2 du sujet pour les tests.
 * <p>
 * Chaque fiche y ajoute ses méthodes statiques : {@code gaecDesTroisChenes()} (F02),
 * {@code moissonneuse()} (F03), {@code moi01(...)} et {@code cha01(...)} (F04),
 * {@code thomasBrousse()} et {@code kevinFaure()} (F05), {@code courroie84455012()} (F09)…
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

    // ----- F03 : catégories et tarifs du document A -----

    public static Categorie moissonneuse() {
        Categorie c = new Categorie("Moissonneuse", UniteFacturation.HECTARE);
        c.ajouterTarif(2025, new BigDecimal("132.00"), new BigDecimal("15.00"));
        c.ajouterTarif(2026, new BigDecimal("138.00"), new BigDecimal("15.00"));
        return c;
    }

    public static Categorie telescopique() {
        Categorie c = new Categorie("Télescopique", UniteFacturation.HEURE);
        c.ajouterTarif(2025, new BigDecimal("22.00"), new BigDecimal("10.00"));
        c.ajouterTarif(2026, new BigDecimal("23.00"), new BigDecimal("10.00"));
        return c;
    }

    public static Categorie charrue() {
        Categorie c = new Categorie("Charrue 4 corps", UniteFacturation.HECTARE);
        c.ajouterTarif(2025, new BigDecimal("17.50"), BigDecimal.ZERO);
        c.ajouterTarif(2026, new BigDecimal("18.00"), BigDecimal.ZERO);
        return c;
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

     // ----- F04 : matériel de l'annexe 2 -----

    /** MOI-01 : moissonneuse New Holland CX5.80, compteur 2 314,5 h. */
    public static Automoteur moi01(Categorie categorie, Agriculteur responsable) {
        return new Automoteur("MOI-01", "Moissonneuse-batteuse", "New Holland", "CX5.80",
                null, null, categorie, responsable, 258, new BigDecimal("2314.5"), null);
    }

    /** TEL-02 : matériel télescopique. */
public static Automoteur tel02(Categorie categorie, Agriculteur responsable) {
    return new Automoteur(
            "TEL-02",
            "Chariot télescopique",
            "Manitou",
            "MT 625",
            null,
            null,
            categorie,
            responsable,
            75,
            new BigDecimal("1250.0"),
            null
    );
}

public static Salarie jeanDupont() {
    return new Salarie(
        "S01",
        "Dupont",
        "Jean",
        LocalDate.of(2020, 1, 1),
        Poste.MECANICIEN_ATELIER,
        new BigDecimal("30.00")
    );
}

    /** CHA-01 : charrue Kuhn Multi-Master 4 corps (largeur et puissance mini : valeurs d'essai). */
    public static OutilAttele cha01(Categorie categorie, Agriculteur responsable) {
        return new OutilAttele("CHA-01", "Charrue 4 corps", "Kuhn", "Multi-Master",
                null, null, categorie, responsable, new BigDecimal("1.80"), 150);
    }

    // ----- F09 : pièces de la fiche d'atelier A-2026-087 (document D) -----

    public static Piece courroie84455012() {
        return new Piece("84455012", "Courroie d'entraînement du batteur", new BigDecimal("186.40"), 3);
    }

    public static Piece graisseGR400() {
        return new Piece("GR-400", "Cartouche de graisse", new BigDecimal("9.80"), 20);
    }
}
