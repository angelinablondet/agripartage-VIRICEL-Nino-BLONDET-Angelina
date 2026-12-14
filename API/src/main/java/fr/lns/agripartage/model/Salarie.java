package fr.lns.agripartage.model;

import fr.lns.agripartage.model.enums.Poste;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class Salarie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 3)
    private String matricule;

    @Column(nullable = false, length = 60)
    private String nom;

    @Column(nullable = false, length = 60)
    private String prenom;

    @Column(nullable = false)
    private LocalDate dateEmbauche;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private Poste poste;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal tauxHoraire;

    protected Salarie() {
    }

    public Salarie(String matricule, String nom, String prenom, LocalDate dateEmbauche,
                   Poste poste, BigDecimal tauxHoraire) {
        if (matricule == null || !matricule.matches("S\\d{2}")) {
            throw new IllegalArgumentException("Matricule attendu : S suivi de 2 chiffres (ex. S02)");
        }
        if (dateEmbauche == null || dateEmbauche.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La date d'embauche ne peut pas être dans le futur");
        }
        this.matricule = matricule;
        this.nom = nom;
        this.prenom = prenom;
        this.dateEmbauche = dateEmbauche;
        this.poste = poste;
        modifierTauxHoraire(tauxHoraire);   // réutilise la même règle
    }

    public void modifierTauxHoraire(BigDecimal nouveauTaux) {
        if (nouveauTaux == null || nouveauTaux.signum() <= 0) {
            throw new IllegalArgumentException("Le taux horaire doit être positif");
        }
        this.tauxHoraire = nouveauTaux;
    }

    public boolean peutConduire() {
        return poste == Poste.CHAUFFEUR_MECANICIEN;
    }

    public Long getId() { return id; }
    public String getMatricule() { return matricule; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public LocalDate getDateEmbauche() { return dateEmbauche; }
    public Poste getPoste() { return poste; }
    public BigDecimal getTauxHoraire() { return tauxHoraire; }
}
