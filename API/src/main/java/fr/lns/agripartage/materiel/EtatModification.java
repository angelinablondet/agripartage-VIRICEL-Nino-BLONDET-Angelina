package fr.lns.agripartage.materiel;

import fr.lns.agripartage.model.enums.EtatMateriel;
import jakarta.validation.constraints.NotNull;

/** Corps JSON de PATCH /api/materiels/{id}/etat. */
public record EtatModification(@NotNull EtatMateriel etat) {
}
