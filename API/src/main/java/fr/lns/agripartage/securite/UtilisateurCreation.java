package fr.lns.agripartage.securite;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corps JSON de POST /api/utilisateurs ; agriculteurId est obligatoire pour ADHERENT et RESPONSABLE. */
public record UtilisateurCreation(
        @NotBlank @Size(max = 60) String identifiant,
        @NotBlank @Size(min = 12, max = 72) String motDePasse,
        @NotNull Role role,
        Long agriculteurId) {

    /** Sans le mot de passe : un record l'afficherait dans les journaux. */
    @Override
    public String toString() {
        return "UtilisateurCreation[identifiant=" + identifiant + ", role=" + role + "]";
    }
}
