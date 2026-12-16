package fr.lns.agripartage.facture;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Une facture dans une liste : totaux et échéance (calculés), jamais l'entité elle-même. */
public record FactureDto(
        String numero,
        Long exploitationId,
        String exploitation,
        String mois,
        LocalDate dateEmission,
        LocalDate echeance,
        StatutFacture statut,
        BigDecimal totalHT,
        BigDecimal tva,
        BigDecimal totalTTC) {

    /** À appeler DANS la transaction : bons, franchises et exploitation sont chargés en LAZY. */
    public static FactureDto depuis(Facture f) {
        return new FactureDto(f.getNumero(), f.getExploitation().getId(),
                f.getExploitation().getRaisonSociale(), f.getMois().toString(), f.getDateEmission(),
                f.dateEcheance(), f.getStatut(), f.totalHT(), f.tva(), f.totalTTC());
    }
}
