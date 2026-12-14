package fr.lns.agripartage.web;

import fr.lns.agripartage.service.SalarieService;
import fr.lns.agripartage.web.dto.SalarieCreation;
import fr.lns.agripartage.web.dto.SalarieDto;
import fr.lns.agripartage.web.dto.TauxHoraireModification;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/salaries")
public class SalarieController {

    private final SalarieService service;

    public SalarieController(SalarieService service) {
        this.service = service;
    }

    @GetMapping
    public List<SalarieDto> lister() {
        return service.lister();
    }

    @PostMapping
    public ResponseEntity<SalarieDto> creer(@Valid @RequestBody SalarieCreation demande) {
        SalarieDto cree = service.creer(demande);
        return ResponseEntity.created(URI.create("/api/salaries/" + cree.id())).body(cree);
    }

    @PatchMapping("/{id}/taux-horaire")
    public SalarieDto modifierTauxHoraire(@PathVariable Long id,
                                          @Valid @RequestBody TauxHoraireModification demande) {
        return service.modifierTauxHoraire(id, demande.tauxHoraire());
    }
}
