package fr.lns.agripartage.facture;

import fr.lns.agripartage.atelier.Intervention;
import fr.lns.agripartage.bon.BonDeTravail;
import fr.lns.agripartage.exploitation.Agriculteur;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Détail d'une facture : représentant destinataire, lignes, totaux et échéance. */
public record FactureDetail(
        String numero,
        Long exploitationId,
        String exploitation,
        String representant,
        String mois,
        LocalDate dateEmission,
        LocalDate echeance,
        StatutFacture statut,
        List<LigneFacture> lignes,
        BigDecimal totalHT,
        BigDecimal tva,
        BigDecimal totalTTC) {

    /** À appeler DANS la transaction : tout est chargé en LAZY. */
    public static FactureDetail depuis(Facture f) {
        List<LigneFacture> lignes = new ArrayList<>();
        f.getBons().stream()
                .sorted(Comparator.comparing(BonDeTravail::getDate).thenComparing(BonDeTravail::getNumero))
                .forEach(b -> {
                    String unite = b.getMateriel().getCategorie().getUnite().name();
                    lignes.add(new LigneFacture("BON", b.getNumero(), b.getDate(),
                            b.getMateriel().getNumeroInventaire() + " " + b.getMateriel().getDesignation(),
                            b.getQuantite(), unite, b.prixUnitaireHT(), b.montantMachineHT()));
                    if (b.getChauffeur() != null) {
                        lignes.add(new LigneFacture("CHAUFFEUR", b.getNumero(), b.getDate(),
                                "Chauffeur " + b.getChauffeur().getPrenom().charAt(0) + ". "
                                        + b.getChauffeur().getNom(),
                                b.getHeuresChauffeur(), "HEURE", b.getTauxHoraireChauffeur(),
                                b.montantChauffeurHT()));
                    }
                });
        f.getFranchises().stream()
                .sorted(Comparator.comparing(Intervention::getDate).thenComparing(Intervention::getNumero))
                .forEach(i -> lignes.add(new LigneFacture("FRANCHISE", i.getNumero(), i.getDate(),
                        "Franchise casse " + i.getNumero(), BigDecimal.ONE, "FORFAIT",
                        i.getMontantFranchise(), i.getMontantFranchise())));
        Agriculteur representant = f.getExploitation().getRepresentant();
        return new FactureDetail(f.getNumero(), f.getExploitation().getId(),
                f.getExploitation().getRaisonSociale(),
                representant == null ? null : representant.nomComplet(), f.getMois().toString(),
                f.getDateEmission(), f.dateEcheance(), f.getStatut(), List.copyOf(lignes),
                f.totalHT(), f.tva(), f.totalTTC());
    }
}
