package fr.lns.agripartage.web.dto;

import fr.lns.agripartage.model.enums.UniteFacturation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corps JSON de POST /api/categories. */
public record CategorieCreation(
        @NotBlank @Size(max = 60) String libelle,
        @NotNull UniteFacturation unite) {
}
