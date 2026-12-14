package fr.lns.agripartage.web.dto;

import fr.lns.agripartage.model.Tarif;
import java.math.BigDecimal;

public record TarifDto(int annee, BigDecimal prixUnitaireHT, BigDecimal tauxMajoration) {

    public static TarifDto depuis(Tarif t) {
        return new TarifDto(t.getAnnee(), t.getPrixUnitaireHT(), t.getTauxMajoration());
    }
}
