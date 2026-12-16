package fr.lns.agripartage.securite;

/** Rôle d'un compte : il décide des actions permises (tableau des droits dans SecurityConfig). */
public enum Role {
    /** Agriculteur : ses réservations, ses bons, les factures de son exploitation. */
    ADHERENT,
    /** Agriculteur responsable d'un matériel : en plus, confirme les réservations de ses matériels. */
    RESPONSABLE,
    /** Salarié : interventions, pièces, état du matériel. */
    ATELIER,
    /** Président, trésorière : adhérents, tarifs, quotas, factures et comptes. */
    GESTION;

    /** Ces rôles n'ont de sens que pour un agriculteur précis. */
    public boolean exigeUnAgriculteur() {
        return this == ADHERENT || this == RESPONSABLE;
    }
}
