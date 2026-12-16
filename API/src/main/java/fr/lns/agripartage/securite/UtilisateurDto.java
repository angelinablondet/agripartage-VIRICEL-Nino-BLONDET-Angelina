package fr.lns.agripartage.securite;

/** Un compte, SANS son mot de passe (même haché). */
public record UtilisateurDto(Long id, String identifiant, Role role, Long agriculteurId, String agriculteur) {

    /** À appeler DANS la transaction : l'agriculteur est chargé en LAZY. */
    public static UtilisateurDto depuis(Utilisateur u) {
        return new UtilisateurDto(u.getId(), u.getIdentifiant(), u.getRole(),
                u.getAgriculteur() == null ? null : u.getAgriculteur().getId(),
                u.getAgriculteur() == null ? null : u.getAgriculteur().nomComplet());
    }
}
