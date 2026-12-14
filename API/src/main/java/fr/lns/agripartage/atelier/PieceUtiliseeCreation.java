package fr.lns.agripartage.atelier;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Corps JSON de POST /api/interventions/{id}/pieces. */
public record PieceUtiliseeCreation(@NotNull Long pieceId, @NotNull @Positive Integer quantite) {
}
