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

/** Corps JSON de POST /api/outils-atteles. */
public record OutilAtteleCreation(
        @NotBlank @Size(max = 20) String numeroInventaire,
        @NotBlank @Size(max = 255) String designation,
        @Size(max = 255) String marque,
        @Size(max = 255) String modele,
        @PastOrPresent LocalDate dateAchat,
        @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal prixAchat,
        @NotNull @Positive @Digits(integer = 3, fraction = 2) BigDecimal largeurTravailM,
        @Positive int puissanceMiniTracteurCh,
        @NotNull Long categorieId,
        @NotNull Long responsableId) {
}