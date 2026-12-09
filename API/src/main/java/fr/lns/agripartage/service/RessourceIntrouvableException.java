package fr.lns.agripartage.service;

/** Levée quand un identifiant ne correspond à rien en base : traduite en 404. */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String ressource, Object id) {
        super(ressource + " " + id + " introuvable");
    }
}
