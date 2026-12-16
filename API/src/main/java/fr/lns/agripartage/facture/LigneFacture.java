package fr.lns.agripartage.facture;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Une ligne imprimée sur la facture (machine, chauffeur ou franchise de casse). */
public record LigneFacture(
        String type,
        String reference,
        LocalDate date,
        String designation,
        BigDecimal quantite,
        String unite,
        BigDecimal prixUnitaireHT,
        BigDecimal montantHT) {
}
