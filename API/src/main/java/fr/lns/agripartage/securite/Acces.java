package fr.lns.agripartage.securite;

import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.Exploitation;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Règles d'accès qui dépendent des DONNÉES (« sa » réservation, « son » matériel), appelées par les services
 * dans leur transaction. Les règles qui ne dépendent que du rôle sont dans SecurityConfig.
 */
@Component
public class Acces {

    private final UtilisateurRepository utilisateurs;

    public Acces(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    public boolean aLeRole(Role role) {
        Authentication connecte = SecurityContextHolder.getContext().getAuthentication();
        return connecte != null && connecte.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + role.name()).equals(a.getAuthority()));
    }

    /** L'agriculteur connecté ; refus si le compte n'est pas celui d'un agriculteur. */
    public Agriculteur agriculteurConnecte() {
        Authentication connecte = SecurityContextHolder.getContext().getAuthentication();
        if (connecte == null) {
            throw new AccessDeniedException("Aucun utilisateur connecté");
        }
        return utilisateurs.findByIdentifiant(connecte.getName())
                .map(Utilisateur::getAgriculteur)
                .orElseThrow(() -> new AccessDeniedException("Votre compte n'est pas celui d'un agriculteur"));
    }

    /** L'agriculteur lui-même, ou la gestion qui agit pour lui. */
    public void exigerSoiMeme(Agriculteur concerne, String messageDeRefus) {
        if (!aLeRole(Role.GESTION)) {
            exigerCetAgriculteur(concerne, messageDeRefus);
        }
    }

    /** L'agriculteur lui-même et personne d'autre, pas même la gestion. */
    public void exigerCetAgriculteur(Agriculteur concerne, String messageDeRefus) {
        if (!agriculteurConnecte().getId().equals(concerne.getId())) {
            throw new AccessDeniedException(messageDeRefus);
        }
    }

    /** Un agriculteur ne lit que les données de son exploitation ; la gestion et l'atelier lisent tout. */
    public void exigerSonExploitation(Exploitation concernee) {
        if (!aLeRole(Role.GESTION) && !aLeRole(Role.ATELIER)
                && !agriculteurConnecte().getExploitation().getId().equals(concernee.getId())) {
            throw new AccessDeniedException("Ces données concernent une autre exploitation");
        }
    }
}
