package fr.lns.agripartage.web.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/** Corps JSON de PATCH /api/salaries/{id}/taux-horaire. */
public record TauxHoraireModification(
        @NotNull @Positive @Digits(integer = 4, fraction = 2) BigDecimal tauxHoraire) {
}
