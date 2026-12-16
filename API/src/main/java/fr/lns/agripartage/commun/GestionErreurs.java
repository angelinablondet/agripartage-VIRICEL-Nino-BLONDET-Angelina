package fr.lns.agripartage.commun;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice   // s'applique à tous les contrôleurs
public class GestionErreurs {

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ProblemDetail introuvable(RessourceIntrouvableException ex) {
        return probleme(HttpStatus.NOT_FOUND, "Ressource introuvable", ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail donneeInvalide(IllegalArgumentException ex) {
        return probleme(HttpStatus.BAD_REQUEST, "Donnée invalide", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException ex) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + " : " + e.getDefaultMessage())
                .reduce((a, b) -> a + " ; " + b)
                .orElse("Requête invalide");
        return probleme(HttpStatus.BAD_REQUEST, "Requête invalide", detail);
    }

    /** JSON mal écrit, ou valeur du mauvais type (date, nombre, énumération). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail corpsIllisible(HttpMessageNotReadableException ex) {
        // On ne renvoie PAS le message de Jackson : il révèle les classes Java.
        return probleme(HttpStatus.BAD_REQUEST, "Requête invalide",
                "Le contenu envoyé est illisible : JSON mal écrit ou valeur du mauvais type");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail parametreManquant(MissingServletRequestParameterException ex) {
        return probleme(HttpStatus.BAD_REQUEST, "Requête invalide",
                ex.getParameterName() + " : paramètre obligatoire");
    }

    /** Par exemple ?annee=abc ou /api/materiels/abc. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail parametreIncorrect(MethodArgumentTypeMismatchException ex) {
        return probleme(HttpStatus.BAD_REQUEST, "Requête invalide", ex.getName() + " : valeur incorrecte");
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail actionImpossible(IllegalStateException ex) {
        return probleme(HttpStatus.CONFLICT, "Action impossible", ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail doublon(DataIntegrityViolationException ex) {
        // On ne renvoie PAS le message SQL : il révèle la structure de la base.
        return probleme(HttpStatus.CONFLICT, "Conflit", "Cette valeur existe déjà");
    }

    /** Connexion refusée : le même message que l'identifiant soit inconnu ou le mot de passe faux. */
    @ExceptionHandler(BadCredentialsException.class)
    public ProblemDetail connexionRefusee(BadCredentialsException ex) {
        return probleme(HttpStatus.UNAUTHORIZED, "Connexion refusée", ex.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail nonConnecte(AuthenticationException ex) {
        return probleme(HttpStatus.UNAUTHORIZED, "Connexion requise", "Jeton absent, invalide ou expiré");
    }

    /** Refus selon les données : le message vient de nos services (Acces). */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail interdit(AccessDeniedException ex) {
        return probleme(HttpStatus.FORBIDDEN, "Action interdite", ex.getMessage());
    }

    /** Refus selon le rôle : le message d'origine est celui de Spring, en anglais. */
    @ExceptionHandler(AuthorizationDeniedException.class)
    public ProblemDetail roleInsuffisant(AuthorizationDeniedException ex) {
        return probleme(HttpStatus.FORBIDDEN, "Action interdite", "Votre rôle ne permet pas cette action");
    }

    private ProblemDetail probleme(HttpStatus statut, String titre, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(statut, detail);
        pd.setTitle(titre);
        return pd;
    }
}
