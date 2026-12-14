package fr.lns.agripartage.materiel;

import fr.lns.agripartage.model.enums.EtatMateriel;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Un seul DTO de lecture pour les deux familles : les attributs de l'autre famille valent null
 * (c'est aussi ce que l'on voit dans la table unique « materiel »).
 */
public record MaterielDetail(
        Long id,
        String famille,
        String numeroInventaire,
        String designation,
        String marque,
        String modele,
        LocalDate dateAchat,
        BigDecimal prixAchat,
        EtatMateriel etat,
        Long categorieId,
        String categorie,
        Long responsableId,
        String responsable,
        Integer puissanceCh,
        BigDecimal compteurHoraire,
        String immatriculation,
        BigDecimal largeurTravailM,
        Integer puissanceMiniTracteurCh) {

    /** À appeler DANS la transaction : categorie et responsable sont chargés en LAZY. */
    public static MaterielDetail depuis(Materiel m) {
        return new MaterielDetail(m.getId(), m.getFamille(), m.getNumeroInventaire(), m.getDesignation(),
                m.getMarque(), m.getModele(), m.getDateAchat(), m.getPrixAchat(), m.getEtat(),
                m.getCategorie().getId(), m.getCategorie().getLibelle(),
                m.getResponsable().getId(), m.getResponsable().nomComplet(),
                m.getPuissanceCh(), m.getCompteurHoraire(), m.getImmatriculation(),
                m.getLargeurTravailM(), m.getPuissanceMiniTracteurCh());
    }
}