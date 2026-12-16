package fr.lns.agripartage.securite;

import fr.lns.agripartage.exploitation.Agriculteur;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Un compte de connexion. Le mot de passe en clair n'est jamais conservé. */
@Entity
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String identifiant;

    @Column(nullable = false, length = 72)
    private String motDePasseHache;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    /** L'agriculteur qui se connecte ; null pour l'atelier et la gestion. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agriculteur_id")
    private Agriculteur agriculteur;

    protected Utilisateur() {
        // constructeur sans argument réservé à JPA
    }

    public Utilisateur(String identifiant, String motDePasseHache, Role role, Agriculteur agriculteur) {
        if (identifiant == null || identifiant.isBlank()) {
            throw new IllegalArgumentException("L'identifiant est obligatoire");
        }
        if (role == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire");
        }
        if (role.exigeUnAgriculteur() && agriculteur == null) {
            throw new IllegalArgumentException("Le rôle " + role + " doit être relié à un agriculteur");
        }
        if (!role.exigeUnAgriculteur() && agriculteur != null) {
            throw new IllegalArgumentException("Le rôle " + role + " n'est pas relié à un agriculteur");
        }
        this.identifiant = identifiant;
        this.motDePasseHache = motDePasseHache;
        this.role = role;
        this.agriculteur = agriculteur;
    }

    public Long getId() {
        return id;
    }

    public String getIdentifiant() {
        return identifiant;
    }

    public String getMotDePasseHache() {
        return motDePasseHache;
    }

    public Role getRole() {
        return role;
    }

    public Agriculteur getAgriculteur() {
        return agriculteur;
    }
}
