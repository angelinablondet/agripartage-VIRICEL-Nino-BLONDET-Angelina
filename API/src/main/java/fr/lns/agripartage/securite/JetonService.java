package fr.lns.agripartage.securite;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Fabrique les jetons. Leur contenu est lisible par tous : aucune information secrète dedans. */
@Service
public class JetonService {

    private static final int DUREE_HEURES = 2;

    private final JwtEncoder encodeur;

    public JetonService(JwtEncoder encodeur) {
        this.encodeur = encodeur;
    }

    public String creerJeton(String identifiant, Role role) {
        Instant maintenant = Instant.now();
        JwtClaimsSet contenu = JwtClaimsSet.builder()
                .subject(identifiant)
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(DUREE_HEURES, ChronoUnit.HOURS))
                .claim("roles", List.of(role.name()))
                .build();
        JwsHeader entete = JwsHeader.with(MacAlgorithm.HS256).build();
        return encodeur.encode(JwtEncoderParameters.from(entete, contenu)).getTokenValue();
    }
}
