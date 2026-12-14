package fr.lns.agripartage.categorie;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

/** Corps JSON de POST /api/categories/{id}/tarifs : le tarif voté en AG pour une année. */
public record TarifCreation(
        @NotNull @Min(2000) @Max(2100) Integer annee,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal prixUnitaireHT,
        @NotNull @PositiveOrZero @Digits(integer = 3, fraction = 2) BigDecimal tauxMajoration) {
}
