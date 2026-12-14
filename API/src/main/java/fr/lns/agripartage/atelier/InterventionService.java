package fr.lns.agripartage.atelier;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.materiel.Materiel;
import fr.lns.agripartage.materiel.MaterielRepository;
import fr.lns.agripartage.salarie.Salarie;
import fr.lns.agripartage.salarie.SalarieRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class InterventionService {

    private final InterventionRepository interventions;
    private final PieceRepository pieces;
    private final MaterielRepository materiels;
    private final SalarieRepository salaries;

    public InterventionService(InterventionRepository interventions, PieceRepository pieces,
                               MaterielRepository materiels, SalarieRepository salaries) {
        this.interventions = interventions;
        this.pieces = pieces;
        this.materiels = materiels;
        this.salaries = salaries;
    }

    /** Toutes les interventions, ou celles d'un matériel (materielId non nul), les plus récentes d'abord. */
    @Transactional(readOnly = true)
    public List<InterventionDto> lister(Long materielId) {
        List<Intervention> trouvees = materielId == null
                ? interventions.findAllByOrderByDateDescNumeroDesc()
                : interventions.findByMaterielIdOrderByDateDescNumeroDesc(materielId);
        return trouvees.stream().map(InterventionDto::depuis).toList();
    }

    @Transactional(readOnly = true)
    public InterventionDto detail(Long id) {
        return InterventionDto.depuis(charger(id));
    }

    public InterventionDto creer(InterventionCreation demande) {
        if (interventions.existsByNumero(demande.numero())) {
            throw new IllegalStateException("La fiche d'atelier " + demande.numero() + " existe déjà");
        }
        Materiel materiel = materiels.findById(demande.materielId())
                .orElseThrow(() -> new RessourceIntrouvableException("Matériel", demande.materielId()));
        Salarie intervenant = salaries.findById(demande.intervenantId())
                .orElseThrow(() -> new RessourceIntrouvableException("Salarié", demande.intervenantId()));
        Intervention intervention = new Intervention(demande.numero(), demande.date(), demande.type(),
                demande.dureeHeures(), demande.description(), materiel, intervenant);
        return InterventionDto.depuis(interventions.save(intervention));
    }

    /** Ajoute une pièce à la fiche : le stock est décrémenté dans la même transaction (tout ou rien). */
    public InterventionDto utiliserPiece(Long interventionId, PieceUtiliseeCreation demande) {
        Intervention intervention = charger(interventionId);
        Piece piece = pieces.findById(demande.pieceId())
                .orElseThrow(() -> new RessourceIntrouvableException("Pièce", demande.pieceId()));
        intervention.utiliserPiece(piece, demande.quantite());
        interventions.flush();   // écrit la nouvelle ligne pour que son identifiant existe avant la conversion
        return InterventionDto.depuis(intervention);
    }

    @Transactional(readOnly = true)
    public CoutEntretienDto coutEntretien(Long materielId, int annee) {
        Materiel materiel = materiels.findById(materielId)
                .orElseThrow(() -> new RessourceIntrouvableException("Matériel", materielId));
        return new CoutEntretienDto(materiel.getId(), materiel.getNumeroInventaire(), annee,
                materiel.coutEntretien(annee));
    }

    private Intervention charger(Long id) {
        return interventions.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Intervention", id));
    }
}
