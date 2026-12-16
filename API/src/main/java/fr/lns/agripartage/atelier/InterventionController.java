package fr.lns.agripartage.atelier;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InterventionController {

    private final InterventionService service;

    public InterventionController(InterventionService service) {
        this.service = service;
    }

    /** GET /api/interventions (option : ?materielId=1). */
    @GetMapping("/api/interventions")
    public List<InterventionDto> lister(@RequestParam(required = false) Long materielId) {
        return service.lister(materielId);
    }

    @GetMapping("/api/interventions/{id}")
    public InterventionDto detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping("/api/interventions")
    public ResponseEntity<InterventionDto> creer(@Valid @RequestBody InterventionCreation demande) {
        InterventionDto cree = service.creer(demande);
        return ResponseEntity.created(URI.create("/api/interventions/" + cree.id())).body(cree);
    }

    @PostMapping("/api/interventions/{id}/pieces")
    @ResponseStatus(HttpStatus.CREATED)
    public InterventionDto utiliserPiece(@PathVariable Long id, @Valid @RequestBody PieceUtiliseeCreation demande) {
        return service.utiliserPiece(id, demande);
    }

    /** Franchise refacturée à l'exploitation chez qui la casse a eu lieu (casse uniquement). */
    @PostMapping("/api/interventions/{id}/franchise")
    public InterventionDto appliquerFranchise(@PathVariable Long id, @Valid @RequestBody Franchise demande) {
        return service.appliquerFranchise(id, demande);
    }

    /** Coût d'entretien d'un matériel sur une année (pièces de toutes ses interventions). */
    @GetMapping("/api/materiels/{materielId}/cout-entretien")
    public CoutEntretienDto coutEntretien(@PathVariable Long materielId, @RequestParam int annee) {
        return service.coutEntretien(materielId, annee);
    }
}
