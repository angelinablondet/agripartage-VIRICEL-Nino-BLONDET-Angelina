package fr.lns.agripartage.reservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Ce que l'API renvoie pour une réservation (jamais l'entité elle-même). */
public record ReservationDto(
        Long id,
        Long materielId,
        String numeroInventaire,
        String designation,
        Long demandeurId,
        String demandeur,
        LocalDateTime dateHeureDemande,
        LocalDateTime debut,
        LocalDateTime fin,
        BigDecimal dureeHeures,
        StatutReservation statut,
        BigDecimal heuresHorsQuota) {

    /** À appeler DANS la transaction : materiel et demandeur sont chargés en LAZY. */
    public static ReservationDto depuis(Reservation r) {
        return new ReservationDto(r.getId(), r.getMateriel().getId(), r.getMateriel().getNumeroInventaire(),
                r.getMateriel().getDesignation(), r.getDemandeur().getId(), r.getDemandeur().nomComplet(),
                r.getDateHeureDemande(), r.getDebut(), r.getFin(), r.dureeHeures(), r.getStatut(),
                r.getHeuresHorsQuota());
    }
}
