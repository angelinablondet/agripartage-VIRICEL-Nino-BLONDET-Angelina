package fr.lns.agripartage.bon;

import fr.lns.agripartage.categorie.UniteFacturation;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Ce que l'API renvoie pour un bon, avec le montant HT calculé (jamais l'entité elle-même). */
public record BonDetail(
        Long id,
        String numero,
        LocalDate date,
        Long materielId,
        String numeroInventaire,
        UniteFacturation unite,
        Long redacteurId,
        String redacteur,
        Long reservationId,
        BigDecimal quantite,
        String commune,
        String observations,
        BigDecimal compteurDepart,
        BigDecimal compteurRetour,
        Long chauffeurId,
        String chauffeur,
        BigDecimal heuresChauffeur,
        BigDecimal tauxHoraireChauffeur,
        boolean facture,
        BigDecimal montantHT) {

    /** À appeler DANS la transaction : les associations sont chargées en LAZY. */
    public static BonDetail depuis(BonDeTravail b) {
        var chauffeur = b.getChauffeur();
        var reservation = b.getReservation();
        return new BonDetail(b.getId(), b.getNumero(), b.getDate(),
                b.getMateriel().getId(), b.getMateriel().getNumeroInventaire(),
                b.getMateriel().getCategorie().getUnite(),
                b.getRedacteur().getId(), b.getRedacteur().nomComplet(),
                reservation == null ? null : reservation.getId(),
                b.getQuantite(), b.getCommune(), b.getObservations(),
                b.getCompteurDepart(), b.getCompteurRetour(),
                chauffeur == null ? null : chauffeur.getId(),
                chauffeur == null ? null : chauffeur.getPrenom() + " " + chauffeur.getNom(),
                b.getHeuresChauffeur(), b.getTauxHoraireChauffeur(),
                b.estFacture(), b.montantHT());
    }
}
