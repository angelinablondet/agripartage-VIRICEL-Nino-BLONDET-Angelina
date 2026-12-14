package fr.lns.agripartage.materiel;

import jakarta.validation.constraints.NotNull;

/** Corps JSON de PATCH /api/materiels/{id}/etat. */
public record EtatModification(@NotNull EtatMateriel etat) {
}
