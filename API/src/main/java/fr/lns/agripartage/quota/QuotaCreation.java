package fr.lns.agripartage.quota;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/** Corps JSON de POST /api/exploitations/{id}/quotas. */
public record QuotaCreation(
        @NotNull Long categorieId,
        @NotNull @Min(2000) @Max(2100) Integer annee,
        @NotNull @Positive @Digits(integer = 5, fraction = 2) BigDecimal heuresPrevues) {
}
