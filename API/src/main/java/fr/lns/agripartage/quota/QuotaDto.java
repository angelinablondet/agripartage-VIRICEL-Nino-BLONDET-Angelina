package fr.lns.agripartage.quota;

import java.math.BigDecimal;

/**
 * Quota renvoyé au client.
 * <p>
 * Heures consommées, restantes et dépassement seront ajoutés avec F06 (réservations confirmées).
 */
public record QuotaDto(Long id, Long categorieId, String categorie, int annee, BigDecimal heuresPrevues) {

    /** À appeler dans une transaction : la catégorie est chargée à la demande (LAZY). */
    public static QuotaDto depuis(QuotaAnnuel q) {
        return new QuotaDto(q.getId(), q.getCategorie().getId(), q.getCategorie().getLibelle(),
                q.getAnnee(), q.getHeuresPrevues());
    }
}
