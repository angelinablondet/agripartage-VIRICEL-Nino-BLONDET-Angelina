package fr.lns.agripartage.atelier;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Corps JSON de POST /api/pieces. */
public record PieceCreation(
        @NotBlank @Size(max = 30) String referenceFournisseur,
        @NotBlank @Size(max = 100) String libelle,
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal prixUnitaire,
        @NotNull @PositiveOrZero Integer quantiteStock) {
}
