package fr.lns.agripartage.atelier;

import java.math.BigDecimal;

/** Réponse de GET /api/materiels/{id}/cout-entretien?annee=2026. */
public record CoutEntretienDto(Long materielId, String numeroInventaire, int annee, BigDecimal cout) {
}
