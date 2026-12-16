package fr.lns.agripartage.quota;

import java.math.BigDecimal;

/**
 * Quota renvoyé au client.
 * <p>
 * Les heures consommées et restantes sont calculées à partir des réservations confirmées.
 */
public record QuotaDto(Long id, Long exploitationId, String exploitation, Long categorieId, String categorie,
                       int annee, BigDecimal heuresPrevues, BigDecimal heuresConsommees,
                       BigDecimal heuresRestantes, boolean depasse) {

    /** À appeler dans une transaction : exploitation, catégorie et réservations sont chargées à la demande (LAZY). */
    public static QuotaDto depuis(QuotaAnnuel q) {
        return new QuotaDto(q.getId(), q.getExploitation().getId(), q.getExploitation().getRaisonSociale(),
                q.getCategorie().getId(), q.getCategorie().getLibelle(), q.getAnnee(), q.getHeuresPrevues(),
                q.heuresConsommees(), q.heuresRestantes(), q.estDepasse());
    }
}
