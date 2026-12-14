package fr.lns.agripartage.web.dto;

import fr.lns.agripartage.model.Salarie;
import fr.lns.agripartage.model.enums.Poste;
import java.math.BigDecimal;
import java.time.LocalDate;

public record SalarieDto(Long id, String matricule, String nom, String prenom, LocalDate dateEmbauche,
                         Poste poste, BigDecimal tauxHoraire, boolean peutConduire) {

    public static SalarieDto depuis(Salarie s) {
        return new SalarieDto(s.getId(), s.getMatricule(), s.getNom(), s.getPrenom(), s.getDateEmbauche(),
                s.getPoste(), s.getTauxHoraire(), s.peutConduire());
    }
}
