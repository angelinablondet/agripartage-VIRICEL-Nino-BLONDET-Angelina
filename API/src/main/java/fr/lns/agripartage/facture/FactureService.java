package fr.lns.agripartage.facture;

import fr.lns.agripartage.atelier.Intervention;
import fr.lns.agripartage.atelier.InterventionRepository;
import fr.lns.agripartage.bon.BonDeTravail;
import fr.lns.agripartage.bon.BonDeTravailRepository;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.securite.Acces;
import fr.lns.agripartage.securite.Role;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FactureService {

    private static final int NUMERO_MAXIMUM = 9999;

    private final FactureRepository factures;
    private final BonDeTravailRepository bons;
    private final InterventionRepository interventions;
    private final Acces acces;

    public FactureService(FactureRepository factures, BonDeTravailRepository bons,
                          InterventionRepository interventions, Acces acces) {
        this.factures = factures;
        this.bons = bons;
        this.interventions = interventions;
        this.acces = acces;
    }

    /** Génère les factures du mois, émises aujourd'hui. */
    public List<FactureDto> generer(YearMonth mois) {
        return generer(mois, LocalDate.now());
    }

    /**
     * Une facture par exploitation ayant des bons non facturés ce mois-là. Les bons déjà facturés sont
     * exclus dès la recherche : générer deux fois le même mois ne refacture rien.
     */
    public List<FactureDto> generer(YearMonth mois, LocalDate dateEmission) {
        // 1. Les bons non facturés du mois
        List<BonDeTravail> aFacturer = bons.findByFactureIsNullAndDateBetween(mois.atDay(1), mois.atEndOfMonth());

        // 2. Groupés par exploitation (par identifiant, ordre stable)
        Map<Long, List<BonDeTravail>> parExploitation = aFacturer.stream()
                .sorted(Comparator.comparing(BonDeTravail::getDate).thenComparing(BonDeTravail::getNumero))
                .collect(Collectors.groupingBy(b -> b.getRedacteur().getExploitation().getId(),
                        TreeMap::new, Collectors.toList()));

        // 3. Une facture par exploitation, avec le numéro suivant
        int sequence = prochaineSequence(dateEmission.getYear());
        List<Facture> creees = new ArrayList<>();
        for (List<BonDeTravail> bonsExploitation : parExploitation.values()) {
            Exploitation exploitation = bonsExploitation.get(0).getRedacteur().getExploitation();
            // Enregistrée AVANT d'y rattacher les bons : sinon la recherche des franchises (étape 4) obligerait
            // Hibernate à écrire des bons liés à une facture absente de la base.
            // La contrainte unique sur le numéro refuse une génération concurrente.
            Facture facture = factures.save(new Facture(formater(dateEmission.getYear(), sequence++), dateEmission,
                    exploitation, mois));
            bonsExploitation.forEach(facture::ajouterBon);
            // 4. Les franchises de casse (non refacturées) des bons facturés
            for (Intervention casse : interventions
                    .findByBonOrigineInAndMontantFranchiseIsNotNullAndFactureIsNull(bonsExploitation)) {
                facture.ajouterFranchise(casse);
            }
            creees.add(facture);
        }
        return creees.stream().map(FactureDto::depuis).toList();
    }

    /** Un agriculteur ne voit que les factures de son exploitation, même s'il ne la précise pas. */
    @Transactional(readOnly = true)
    public List<FactureDto> lister(Long exploitationId, StatutFacture statut) {
        Long visible = exploitationId;
        if (!acces.aLeRole(Role.GESTION)) {
            visible = acces.agriculteurConnecte().getExploitation().getId();
            if (exploitationId != null && !exploitationId.equals(visible)) {
                throw new AccessDeniedException("Ces données concernent une autre exploitation");
            }
        }
        return factures.rechercher(visible, statut).stream().map(FactureDto::depuis).toList();
    }

    @Transactional(readOnly = true)
    public FactureDetail detail(String numero) {
        Facture facture = charger(numero);
        acces.exigerSonExploitation(facture.getExploitation());
        return FactureDetail.depuis(facture);
    }

    /** Refus (IllegalStateException -> 409) si la facture est déjà payée : règle dans l'entité. */
    public FactureDetail payer(String numero) {
        Facture facture = charger(numero);
        facture.marquerPayee();
        return FactureDetail.depuis(facture);
    }

    /** Tous les matins à 6 h : les factures émises dont l'échéance est dépassée passent « en retard ». */
    @Scheduled(cron = "0 0 6 * * *")
    @Transactional
    public void marquerLesRetards() {
        marquerLesRetards(LocalDate.now());
    }

    /** Version testable (la date du jour est un paramètre) ; renvoie le nombre de factures passées en retard. */
    public int marquerLesRetards(LocalDate aujourdHui) {
        List<Facture> emises = factures.findByStatut(StatutFacture.EMISE);
        emises.forEach(f -> f.marquerEnRetard(aujourdHui));
        return (int) emises.stream().filter(f -> f.getStatut() == StatutFacture.EN_RETARD).count();
    }

    /** Dernier numéro de l'année + 1 (2026-0213 -> 214), calculé dans la transaction de génération. */
    private int prochaineSequence(int annee) {
        int suivante = factures.dernierNumero(annee + "-%")
                .map(numero -> Integer.parseInt(numero.substring(5)) + 1)
                .orElse(1);
        if (suivante > NUMERO_MAXIMUM) {
            throw new IllegalStateException("Plus de numéro de facture disponible pour " + annee);
        }
        return suivante;
    }

    private static String formater(int annee, int sequence) {
        if (sequence > NUMERO_MAXIMUM) {
            throw new IllegalStateException("Plus de numéro de facture disponible pour " + annee);
        }
        return String.format("%d-%04d", annee, sequence);
    }

    private Facture charger(String numero) {
        return factures.findByNumero(numero)
                .orElseThrow(() -> new RessourceIntrouvableException("Facture", numero));
    }
}
