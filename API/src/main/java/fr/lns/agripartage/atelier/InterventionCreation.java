package fr.lns.agripartage.atelier;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Corps JSON de POST /api/interventions ; bonOrigineId est obligatoire pour une casse, interdit sinon. */
public record InterventionCreation(
        @NotBlank @Pattern(regexp = "A-\\d{4}-\\d{3}", message = "format A-AAAA-NNN attendu (ex. A-2026-087)") String numero,
        @NotNull @PastOrPresent LocalDate date,
        @NotNull TypeIntervention type,
        @NotNull @Positive @Digits(integer = 3, fraction = 2) BigDecimal dureeHeures,
        @Size(max = 1000) String description,
        @NotNull Long materielId,
        @NotNull Long intervenantId,
        Long bonOrigineId) {
}
