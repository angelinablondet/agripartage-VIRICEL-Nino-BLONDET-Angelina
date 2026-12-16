package fr.lns.agripartage.securite;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.AgriculteurRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UtilisateurService {

    private static final int OCTETS_MAXIMUM_BCRYPT = 72;

    private final UtilisateurRepository utilisateurs;
    private final AgriculteurRepository agriculteurs;
    private final PasswordEncoder encodeur;
    private final JetonService jetons;
    private final String empreinteFactice;

    public UtilisateurService(UtilisateurRepository utilisateurs, AgriculteurRepository agriculteurs,
                              PasswordEncoder encodeur, JetonService jetons) {
        this.utilisateurs = utilisateurs;
        this.agriculteurs = agriculteurs;
        this.encodeur = encodeur;
        this.jetons = jetons;
        this.empreinteFactice = encodeur.encode("compte inexistant");
    }

    /** Vérifie le mot de passe et renvoie un jeton ; refus identique si le compte n'existe pas. */
    @Transactional(readOnly = true)
    public String connecter(String identifiant, String motDePasse) {
        Utilisateur utilisateur = utilisateurs.findByIdentifiant(identifiant).orElse(null);
        // BCrypt est calculé même pour un compte inconnu : le temps de réponse ne révèle pas les comptes existants.
        boolean correct = encodeur.matches(motDePasse,
                utilisateur == null ? empreinteFactice : utilisateur.getMotDePasseHache());
        if (utilisateur == null || !correct) {
            throw new BadCredentialsException("Identifiant ou mot de passe incorrect");
        }
        return jetons.creerJeton(utilisateur.getIdentifiant(), utilisateur.getRole());
    }

    @Transactional(readOnly = true)
    public List<UtilisateurDto> lister() {
        return utilisateurs.findAllByOrderByIdentifiant().stream().map(UtilisateurDto::depuis).toList();
    }

    public UtilisateurDto creer(UtilisateurCreation c) {
        if (utilisateurs.existsByIdentifiant(c.identifiant())) {
            throw new IllegalStateException("L'identifiant " + c.identifiant() + " existe déjà");
        }
        if (c.motDePasse().getBytes(StandardCharsets.UTF_8).length > OCTETS_MAXIMUM_BCRYPT) {
            throw new IllegalArgumentException("motDePasse : trop long (un caractère accentué compte double)");
        }
        Agriculteur agriculteur = c.agriculteurId() == null ? null : agriculteurs.findById(c.agriculteurId())
                .orElseThrow(() -> new RessourceIntrouvableException("Agriculteur", c.agriculteurId()));
        return UtilisateurDto.depuis(utilisateurs.save(new Utilisateur(c.identifiant(),
                encodeur.encode(c.motDePasse()), c.role(), agriculteur)));
    }
}
