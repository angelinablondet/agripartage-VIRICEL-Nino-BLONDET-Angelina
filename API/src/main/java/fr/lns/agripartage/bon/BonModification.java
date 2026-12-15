package fr.lns.agripartage.bon;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Corps JSON de PUT /api/bons/{id} : correction d'un bon non facturé. */
public record BonModification(
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal quantite,
        @NotBlank @Size(max = 80) String commune,
        @Size(max = 500) String observations,
        @PositiveOrZero @Digits(integer = 9, fraction = 1) BigDecimal compteurDepart,
        @PositiveOrZero @Digits(integer = 9, fraction = 1) BigDecimal compteurRetour) {
}
