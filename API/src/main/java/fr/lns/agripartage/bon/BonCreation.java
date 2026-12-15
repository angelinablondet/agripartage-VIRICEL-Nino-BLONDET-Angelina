package fr.lns.agripartage.bon;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Corps JSON de POST /api/bons (reservationId, chauffeurId et heuresChauffeur sont facultatifs). */
public record BonCreation(
        @NotBlank @Size(max = 10) String numero,
        @NotNull LocalDate date,
        @NotNull Long materielId,
        @NotNull Long redacteurId,
        Long reservationId,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal quantite,
        @NotBlank @Size(max = 80) String commune,
        @Size(max = 500) String observations,
        @PositiveOrZero @Digits(integer = 9, fraction = 1) BigDecimal compteurDepart,
        @PositiveOrZero @Digits(integer = 9, fraction = 1) BigDecimal compteurRetour,
        Long chauffeurId,
        @Positive @Digits(integer = 3, fraction = 2) BigDecimal heuresChauffeur) {
}
