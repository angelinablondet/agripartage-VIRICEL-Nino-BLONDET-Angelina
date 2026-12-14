package fr.lns.agripartage.materiel;

import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.categorie.Categorie;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;
import java.time.LocalDate;


@Entity
@DiscriminatorValue("OUTIL_ATTELE")
public class OutilAttele extends Materiel {

    @Column(precision = 5, scale = 2)
    private BigDecimal largeurTravailM;

    private Integer puissanceMiniTracteurCh;

    protected OutilAttele() {
        // réservé à JPA
    }

    public OutilAttele(String numeroInventaire, String designation, String marque, String modele,
                       LocalDate dateAchat, BigDecimal prixAchat, Categorie categorie,
                       Agriculteur responsable, BigDecimal largeurTravailM,
                       int puissanceMiniTracteurCh) {
        super(numeroInventaire, designation, marque, modele, dateAchat, prixAchat,
                categorie, responsable);
        if (largeurTravailM == null || largeurTravailM.signum() <= 0) {
            throw new IllegalArgumentException("La largeur de travail doit être positive");
        }
        if (puissanceMiniTracteurCh <= 0) {
            throw new IllegalArgumentException("La puissance minimale doit être positive");
        }
        this.largeurTravailM = largeurTravailM;
        this.puissanceMiniTracteurCh = puissanceMiniTracteurCh;
    }

    @Override
    public boolean aUnCompteurHoraire() {
        return false;
    }

    @Override
    public String getFamille() {
        return "OUTIL_ATTELE";
    }

    @Override
    public BigDecimal getLargeurTravailM() {
        return largeurTravailM;
    }

    @Override
    public Integer getPuissanceMiniTracteurCh() {
        return puissanceMiniTracteurCh;
    }
}
