package fr.lns.agripartage.materiel;

import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.categorie.Categorie;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;
import java.time.LocalDate;


@Entity
@DiscriminatorValue("AUTOMOTEUR")
public class Automoteur extends Materiel {

    // SINGLE_TABLE : ces colonnes sont vides pour un outil attelé, donc nullables en base.
    private Integer puissanceCh;

    @Column(precision = 10, scale = 1)
    private BigDecimal compteurHoraire;

    @Column(length = 15)
    private String immatriculation;   // facultative

    protected Automoteur() {
        // réservé à JPA
    }

    public Automoteur(String numeroInventaire, String designation, String marque, String modele,
                      LocalDate dateAchat, BigDecimal prixAchat, Categorie categorie,
                      Agriculteur responsable, int puissanceCh, BigDecimal compteurHoraire,
                      String immatriculation) {
        super(numeroInventaire, designation, marque, modele, dateAchat, prixAchat,
                categorie, responsable);
        if (puissanceCh <= 0) {
            throw new IllegalArgumentException("La puissance doit être positive");
        }
        if (compteurHoraire == null || compteurHoraire.signum() < 0) {
            throw new IllegalArgumentException("Le compteur horaire doit être positif ou nul");
        }
        this.puissanceCh = puissanceCh;
        this.compteurHoraire = compteurHoraire;
        this.immatriculation = immatriculation;
    }

    @Override
    public boolean aUnCompteurHoraire() {
        return true;
    }

    @Override
    public String getFamille() {
        return "AUTOMOTEUR";
    }

    public void mettreAJourCompteur(BigDecimal nouveauCompteur) {
        if (nouveauCompteur == null) {
            throw new IllegalArgumentException("Le compteur horaire est obligatoire");
        }
        if (nouveauCompteur.compareTo(compteurHoraire) < 0) {
            throw new IllegalArgumentException("Le compteur horaire ne peut pas diminuer");
        }
        this.compteurHoraire = nouveauCompteur;
    }

    @Override
    public Integer getPuissanceCh() {
        return puissanceCh;
    }

    @Override
    public BigDecimal getCompteurHoraire() {
        return compteurHoraire;
    }

    @Override
    public String getImmatriculation() {
        return immatriculation;
    }
}