package fr.lns.agripartage.atelier;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/** Corps JSON de POST /api/interventions/{id}/franchise : part de la casse à la charge de l'exploitation. */
public record Franchise(
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal montant) {
}
