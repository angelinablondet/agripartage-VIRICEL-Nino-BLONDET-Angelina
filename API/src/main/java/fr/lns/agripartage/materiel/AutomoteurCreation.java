package fr.lns.agripartage.materiel;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Corps JSON de POST /api/automoteurs. */
public record AutomoteurCreation(
        @NotBlank @Size(max = 20) String numeroInventaire,
        @NotBlank @Size(max = 255) String designation,
        @Size(max = 255) String marque,
        @Size(max = 255) String modele,
        @PastOrPresent LocalDate dateAchat,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal prixAchat,
        @Positive int puissanceCh,
        @NotNull @PositiveOrZero @Digits(integer = 9, fraction = 1) BigDecimal compteurHoraire,
        @Size(max = 15) String immatriculation,
        @NotNull Long categorieId,
        @NotNull Long responsableId) {
}
