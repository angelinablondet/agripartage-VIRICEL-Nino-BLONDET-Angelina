package fr.lns.agripartage.facture;

import java.time.YearMonth;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/factures")
public class FactureController {

    private final FactureService service;

    public FactureController(FactureService service) {
        this.service = service;
    }

    /** Une facture par exploitation ayant des bons non facturés ; liste vide si rien n'est à facturer. */
    @PostMapping("/generer")
    public ResponseEntity<List<FactureDto>> generer(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth mois) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.generer(mois));
    }

    @GetMapping
    public List<FactureDto> lister(@RequestParam(name = "exploitation", required = false) Long exploitationId,
                                   @RequestParam(required = false) StatutFacture statut) {
        return service.lister(exploitationId, statut);
    }

    @GetMapping("/{numero}")
    public FactureDetail detail(@PathVariable String numero) {
        return service.detail(numero);
    }

    @PostMapping("/{numero}/payer")
    public FactureDetail payer(@PathVariable String numero) {
        return service.payer(numero);
    }
}
