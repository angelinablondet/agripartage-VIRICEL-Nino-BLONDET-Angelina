package fr.lns.agripartage.securite;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.DispatcherType;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Qui a le droit d'appeler quoi, selon le rôle. Les règles qui dépendent des données (« seul le responsable
 * de CE matériel confirme ») sont dans les services, avec Acces.
 */
@Configuration
public class SecurityConfig {

    private static final int SECRET_OCTETS_MINIMUM = 32;

    private static final String ADHERENT = Role.ADHERENT.name();
    private static final String RESPONSABLE = Role.RESPONSABLE.name();
    private static final String ATELIER = Role.ATELIER.name();
    private static final String GESTION = Role.GESTION.name();

    private final SecretKey cle;

    public SecurityConfig(@Value("${app.jwt.secret}") String secret) {
        byte[] octets = secret.getBytes(StandardCharsets.UTF_8);
        if (octets.length < SECRET_OCTETS_MINIMUM) {
            throw new IllegalStateException("JWT_SECRET est absent ou trop court : "
                    + SECRET_OCTETS_MINIMUM + " caractères aléatoires minimum (voir API/.env.example)");
        }
        this.cle = new SecretKeySpec(octets, "HmacSHA256");
    }

    @Bean
    SecurityFilterChain filtres(HttpSecurity http, AuthenticationEntryPoint nonConnecte,
                                AccessDeniedHandler interdit) throws Exception {
        http
            .cors(Customizer.withDefaults())   // règles de CorsConfig
            // Une attaque CSRF profite d'un cookie envoyé tout seul par le navigateur. L'API n'en utilise aucun :
            // le jeton est ajouté à la main dans un en-tête. À revoir si l'API se met un jour à utiliser un cookie.
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // La PREMIÈRE règle qui correspond s'applique : du plus précis au plus général.
            .authorizeHttpRequests(auth -> auth
                // Page d'erreur interne : la requête d'origine a déjà été contrôlée.
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                // Public
                .requestMatchers(HttpMethod.GET, "/actuator/health", "/v3/api-docs").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/connexion").permitAll()
                // Réservations et bons
                .requestMatchers(HttpMethod.POST, "/api/reservations/*/confirmer").hasRole(RESPONSABLE)
                .requestMatchers(HttpMethod.POST, "/api/reservations", "/api/reservations/*/annuler", "/api/bons")
                    .hasAnyRole(ADHERENT, RESPONSABLE, GESTION)
                .requestMatchers(HttpMethod.PUT, "/api/bons/*").hasAnyRole(ADHERENT, RESPONSABLE, GESTION)
                // Atelier
                .requestMatchers(HttpMethod.POST, "/api/interventions/**", "/api/pieces").hasAnyRole(ATELIER, GESTION)
                .requestMatchers(HttpMethod.PATCH, "/api/pieces/*/stock", "/api/materiels/*/etat")
                    .hasAnyRole(ATELIER, GESTION)
                // Lecture
                .requestMatchers(HttpMethod.GET, "/api/utilisateurs/**").hasRole(GESTION)
                .requestMatchers(HttpMethod.GET, "/api/factures/**").hasAnyRole(ADHERENT, RESPONSABLE, GESTION)
                .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                // Tout le reste (adhérents, tarifs, quotas, factures, comptes…) : une écriture oubliée
                // ici est donc réservée à la gestion, jamais ouverte à tous.
                .anyRequest().hasRole(GESTION))
            .exceptionHandling(e -> e.authenticationEntryPoint(nonConnecte).accessDeniedHandler(interdit))
            .oauth2ResourceServer(o -> o
                .authenticationEntryPoint(nonConnecte)
                .accessDeniedHandler(interdit)
                .jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseurDeRoles())));
        return http.build();
    }

    /** 401 : confié à GestionErreurs, pour que toutes les erreurs aient le même format. */
    @Bean
    AuthenticationEntryPoint nonConnecte(
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver erreurs) {
        return (requete, reponse, ex) -> {
            reponse.setHeader("WWW-Authenticate", "Bearer");
            erreurs.resolveException(requete, reponse, null, ex);
        };
    }

    /** 403 : idem. */
    @Bean
    AccessDeniedHandler interdit(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver erreurs) {
        return (requete, reponse, ex) -> erreurs.resolveException(requete, reponse, null, ex);
    }

    /** Lit la revendication « roles » du jeton et la transforme en ROLE_xxx. */
    private static JwtAuthenticationConverter convertisseurDeRoles() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(roles);
        return convertisseur;
    }

    @Bean
    JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(cle).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(cle));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
