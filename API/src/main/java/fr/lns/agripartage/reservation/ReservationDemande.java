package fr.lns.agripartage.reservation;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/** Corps JSON de POST /api/reservations. */
public record ReservationDemande(
        @NotNull Long materielId,
        @NotNull Long demandeurId,
        @NotNull LocalDateTime debut,
        @NotNull LocalDateTime fin) {
}
