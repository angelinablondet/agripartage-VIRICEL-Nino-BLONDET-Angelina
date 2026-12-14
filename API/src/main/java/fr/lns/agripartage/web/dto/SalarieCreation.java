package fr.lns.agripartage.web.dto;

import fr.lns.agripartage.model.enums.Poste;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Corps JSON de POST /api/salaries. */
public record SalarieCreation(
        @NotBlank @Pattern(regexp = "S\\d{2}", message = "S suivi de 2 chiffres attendu (ex. S02)") String matricule,
        @NotBlank @Size(max = 60) String nom,
        @NotBlank @Size(max = 60) String prenom,
        @NotNull @PastOrPresent LocalDate dateEmbauche,
        @NotNull Poste poste,
        @NotNull @Positive @Digits(integer = 4, fraction = 2) BigDecimal tauxHoraire) {
}
