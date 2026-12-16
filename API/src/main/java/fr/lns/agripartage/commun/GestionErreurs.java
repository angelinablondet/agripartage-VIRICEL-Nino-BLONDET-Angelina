package fr.lns.agripartage.commun;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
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

    private ProblemDetail probleme(HttpStatus statut, String titre, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(statut, detail);
        pd.setTitle(titre);
        return pd;
    }
}
