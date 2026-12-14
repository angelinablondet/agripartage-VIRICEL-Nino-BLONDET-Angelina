package fr.lns.agripartage.atelier;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Corps JSON de PATCH /api/pieces/{id}/stock : quantité reçue du fournisseur. */
public record Reapprovisionnement(@NotNull @Positive Integer quantite) {
}
