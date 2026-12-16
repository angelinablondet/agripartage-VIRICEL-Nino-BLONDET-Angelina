package fr.lns.agripartage.bon;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.AgriculteurRepository;
import fr.lns.agripartage.exploitation.Exploitation;
import fr.lns.agripartage.exploitation.ExploitationRepository;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.materiel.MaterielRepository;
import fr.lns.agripartage.reservation.Reservation;
import fr.lns.agripartage.reservation.ReservationRepository;
import fr.lns.agripartage.salarie.Salarie;
import fr.lns.agripartage.salarie.SalarieRepository;
import fr.lns.agripartage.securite.Acces;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BonService {

    private final BonDeTravailRepository bons;
    private final MaterielRepository materiels;
    private final AgriculteurRepository agriculteurs;
    private final ReservationRepository reservations;
    private final SalarieRepository salaries;
    private final ExploitationRepository exploitations;
    private final Acces acces;

    public BonService(BonDeTravailRepository bons, MaterielRepository materiels,
                      AgriculteurRepository agriculteurs, ReservationRepository reservations,
                      SalarieRepository salaries, ExploitationRepository exploitations, Acces acces) {
        this.bons = bons;
        this.materiels = materiels;
        this.agriculteurs = agriculteurs;
        this.reservations = reservations;
        this.salaries = salaries;
        this.exploitations = exploitations;
        this.acces = acces;
    }

    /** Bons d'une exploitation sur un mois, triés par date puis par numéro. */
    @Transactional(readOnly = true)
    public List<BonDetail> lister(Long exploitationId, YearMonth mois) {
        Exploitation exploitation = exploitations.findById(exploitationId)
                .orElseThrow(() -> new RessourceIntrouvableException("Exploitation", exploitationId));
        acces.exigerSonExploitation(exploitation);
        return bons.findByRedacteurExploitationAndDateBetween(exploitation, mois.atDay(1), mois.atEndOfMonth())
                .stream()
                .sorted(Comparator.comparing(BonDeTravail::getDate).thenComparing(BonDeTravail::getNumero))
                .map(BonDetail::depuis)
                .toList();
    }

    @Transactional(readOnly = true)
    public BonDetail detail(Long id) {
        BonDeTravail bon = charger(id);
        acces.exigerSonExploitation(bon.getRedacteur().getExploitation());
        return BonDetail.depuis(bon);
    }

    public BonDetail saisir(BonCreation c) {
        if (bons.existsByNumero(c.numero())) {
            throw new IllegalStateException("Le bon " + c.numero() + " existe déjà");
        }
        if ((c.chauffeurId() == null) != (c.heuresChauffeur() == null)) {
            throw new IllegalArgumentException("chauffeurId et heuresChauffeur vont ensemble");
        }
        Materiel materiel = materiels.findById(c.materielId())
                .orElseThrow(() -> new RessourceIntrouvableException("Matériel", c.materielId()));
        Agriculteur redacteur = agriculteurs.findById(c.redacteurId())
                .orElseThrow(() -> new RessourceIntrouvableException("Agriculteur", c.redacteurId()));

        acces.exigerSoiMeme(redacteur, "Vous ne pouvez saisir que vos propres bons");
        BonDeTravail bon = new BonDeTravail(c.numero(), c.date(), materiel, redacteur,
                c.quantite(), c.commune(), c.compteurDepart(), c.compteurRetour());
        bon.noter(c.observations());

        if (c.reservationId() != null) {
            Reservation reservation = reservations.findById(c.reservationId())
                    .orElseThrow(() -> new RessourceIntrouvableException("Réservation", c.reservationId()));
            bon.rattacher(reservation);
        }
        if (c.chauffeurId() != null) {
            Salarie salarie = salaries.findById(c.chauffeurId())
                    .orElseThrow(() -> new RessourceIntrouvableException("Salarié", c.chauffeurId()));
            bon.affecterChauffeur(salarie, c.heuresChauffeur());
        }
        // Le compteur du matériel reste à jour sans saisie supplémentaire (il ne peut pas diminuer).
        if (materiel.aUnCompteurHoraire()) {
            materiel.mettreAJourCompteur(c.compteurRetour());
        }
        return BonDetail.depuis(bons.save(bon));
    }

    /** Refus (IllegalStateException -> 409) si le bon est déjà facturé : règle dans l'entité. */
    public BonDetail corriger(Long id, BonModification m) {
        BonDeTravail bon = charger(id);
        acces.exigerSoiMeme(bon.getRedacteur(), "Vous ne pouvez corriger que vos propres bons");
        bon.corriger(m.quantite(), m.commune(), m.observations(), m.compteurDepart(), m.compteurRetour());
        Materiel materiel = bon.getMateriel();
        if (materiel.aUnCompteurHoraire() && bon.getCompteurRetour().compareTo(materiel.getCompteurHoraire()) > 0) {
            materiel.mettreAJourCompteur(bon.getCompteurRetour());
        }
        return BonDetail.depuis(bon);
    }

    private BonDeTravail charger(Long id) {
        return bons.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Bon de travail", id));
    }
}
