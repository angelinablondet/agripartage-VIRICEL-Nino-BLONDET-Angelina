package fr.lns.agripartage.atelier;

import fr.lns.agripartage.bon.BonDeTravail;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Fiche d'atelier renvoyée au client, avec ses pièces et leur coût. */
public record InterventionDto(Long id, String numero, LocalDate date, TypeIntervention type, BigDecimal dureeHeures,
                              String description, Long materielId, String numeroInventaire,
                              Long intervenantId, String intervenant,
                              List<PieceUtiliseeDto> pieces, BigDecimal coutPieces,
                              Long bonOrigineId, String bonOrigine,
                              BigDecimal montantFranchise, boolean refacturee) {

    /** À appeler dans une transaction : matériel, intervenant, pièces et bon sont chargés à la demande (LAZY). */
    public static InterventionDto depuis(Intervention i) {
        BonDeTravail bon = i.getBonOrigine();   // nul sauf pour une casse
        return new InterventionDto(i.getId(), i.getNumero(), i.getDate(), i.getType(), i.getDureeHeures(),
                i.getDescription(), i.getMateriel().getId(), i.getMateriel().getNumeroInventaire(),
                i.getIntervenant().getId(), i.getIntervenant().getPrenom() + " " + i.getIntervenant().getNom(),
                i.getPiecesUtilisees().stream().map(PieceUtiliseeDto::depuis).toList(), i.coutPieces(),
                bon == null ? null : bon.getId(), bon == null ? null : bon.getNumero(),
                i.getMontantFranchise(), i.estRefacturee());
    }
}
