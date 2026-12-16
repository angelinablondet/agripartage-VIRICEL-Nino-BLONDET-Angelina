package fr.lns.agripartage.securite;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Au démarrage, crée le premier compte GESTION s'il n'existe encore aucun compte : sans lui, personne ne
 * pourrait se connecter. L'identifiant et le mot de passe viennent de ADMIN_IDENTIFIANT et ADMIN_MOT_DE_PASSE.
 */
@Component
public class PremierCompte implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(PremierCompte.class);
    private static final int LONGUEUR_MINIMUM = 12;

    private final UtilisateurRepository utilisateurs;
    private final UtilisateurService service;
    private final String identifiant;
    private final String motDePasse;

    public PremierCompte(UtilisateurRepository utilisateurs, UtilisateurService service,
                         @Value("${app.admin.identifiant}") String identifiant,
                         @Value("${app.admin.mot-de-passe}") String motDePasse) {
        this.utilisateurs = utilisateurs;
        this.service = service;
        this.identifiant = identifiant;
        this.motDePasse = motDePasse;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (utilisateurs.count() > 0) {
            return;
        }
        if (motDePasse.length() < LONGUEUR_MINIMUM) {
            LOG.warn("Aucun compte en base : définir ADMIN_MOT_DE_PASSE ({} caractères minimum) puis redémarrer",
                    LONGUEUR_MINIMUM);
            return;
        }
        service.creer(new UtilisateurCreation(identifiant, motDePasse, Role.GESTION, null));
        LOG.info("Premier compte GESTION créé : {}", identifiant);
    }
}
