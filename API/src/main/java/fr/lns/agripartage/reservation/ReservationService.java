package fr.lns.agripartage.reservation;

import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.AgriculteurRepository;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.materiel.MaterielRepository;
import fr.lns.agripartage.quota.QuotaAnnuelRepository;
import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.securite.Acces;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReservationService {

    private final ReservationRepository reservations;
    private final MaterielRepository materiels;
    private final AgriculteurRepository agriculteurs;
    private final QuotaAnnuelRepository quotas;
    private final Acces acces;

    public ReservationService(ReservationRepository reservations, MaterielRepository materiels,
                              AgriculteurRepository agriculteurs, QuotaAnnuelRepository quotas,
                              Acces acces) {
        this.reservations = reservations;
        this.materiels = materiels;
        this.agriculteurs = agriculteurs;
        this.quotas = quotas;
        this.acces = acces;
    }

    /** Planning trié par début ; chaque filtre est facultatif. */
    @Transactional(readOnly = true)
    public List<ReservationDto> lister(Long materielId, StatutReservation statut,
                                       LocalDateTime du, LocalDateTime au) {
        return reservations.planning(materielId, statut, du, au).stream()
                .map(ReservationDto::depuis).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> reservationsDuMateriel(Long materielId) {
        if (!materiels.existsById(materielId)) {
            throw new RessourceIntrouvableException("Matériel", materielId);
        }
        return lister(materielId, null, null, null);
    }

    public ReservationDto demander(ReservationDemande demande) {
        Materiel materiel = materiels.findById(demande.materielId())
                .orElseThrow(() -> new RessourceIntrouvableException("Matériel", demande.materielId()));
        Agriculteur demandeur = agriculteurs.findById(demande.demandeurId())
                .orElseThrow(() -> new RessourceIntrouvableException("Agriculteur", demande.demandeurId()));
        acces.exigerSoiMeme(demandeur, "Vous ne pouvez réserver que pour vous-même");
        Reservation reservation = new Reservation(materiel, demandeur, demande.debut(), demande.fin());
        return ReservationDto.depuis(reservations.save(reservation));
    }

    /** Verrouille le matériel, cherche les conflits, puis laisse l'entité appliquer la règle. */
    public ReservationDto confirmer(Long id) {
        Reservation r = charger(id);
        // 1. Verrou : une autre confirmation sur ce matériel attend la fin de notre transaction.
        Materiel materiel = materiels.findByIdPourMiseAJour(r.getMateriel().getId())
                .orElseThrow(() -> new RessourceIntrouvableException("Matériel", r.getMateriel().getId()));
        acces.exigerCetAgriculteur(materiel.getResponsable(), "Vous n'êtes pas responsable de ce matériel");
        // 2. Les réservations confirmées qui chevauchent (calculé par la base).
        List<Reservation> conflits = reservations.chevauchements(materiel,
                StatutReservation.CONFIRMEE, r.getId(), r.getDebut(), r.getFin());
        // 3. La règle métier reste dans l'entité.
        r.confirmer(conflits);
        // 4. Décompte sur le quota de l'exploitation, s'il existe (année du début de la réservation).
        quotas.findByExploitationAndCategorieAndAnnee(r.getDemandeur().getExploitation(),
                materiel.getCategorie(), r.getDebut().getYear()).ifPresent(quota -> quota.imputer(r));
        return ReservationDto.depuis(r);
    }

    public ReservationDto annuler(Long id) {
        Reservation r = charger(id);
        acces.exigerSoiMeme(r.getDemandeur(), "Vous ne pouvez annuler que vos propres réservations");
        r.annuler();   // entité managée : enregistrée en fin de transaction
        return ReservationDto.depuis(r);
    }

    private Reservation charger(Long id) {
        return reservations.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Réservation", id));
    }
}
