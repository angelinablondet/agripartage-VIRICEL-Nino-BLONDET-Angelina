package fr.lns.agripartage.bon;

import jakarta.validation.Valid;
import java.net.URI;
import java.time.YearMonth;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bons")
public class BonController {

    private final BonService service;

    public BonController(BonService service) {
        this.service = service;
    }

    @GetMapping
    public List<BonDetail> lister(@RequestParam("exploitation") Long exploitationId,
                                  @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth mois) {
        return service.lister(exploitationId, mois);
    }

    @GetMapping("/{id}")
    public BonDetail detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping
    public ResponseEntity<BonDetail> saisir(@Valid @RequestBody BonCreation demande) {
        BonDetail cree = service.saisir(demande);
        return ResponseEntity.created(URI.create("/api/bons/" + cree.id())).body(cree);
    }

    @PutMapping("/{id}")
    public BonDetail corriger(@PathVariable Long id, @Valid @RequestBody BonModification demande) {
        return service.corriger(id, demande);
    }
}
