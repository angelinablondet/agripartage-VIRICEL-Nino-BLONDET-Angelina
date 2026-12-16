package fr.lns.agripartage.quota;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class QuotaController {

    private final QuotaService service;

    public QuotaController(QuotaService service) {
        this.service = service;
    }

    /** GET /api/exploitations/1/quotas?annee=2026 (sans annee : toutes les années). */
    @GetMapping("/api/exploitations/{exploitationId}/quotas")
    public List<QuotaDto> lister(@PathVariable Long exploitationId,
                                 @RequestParam(required = false) Integer annee) {
        return service.lister(exploitationId, annee);
    }

    /** GET /api/quotas/depasses?annee=2026 : qui a dépassé ses heures prévues ? */
    @GetMapping("/api/quotas/depasses")
    public List<QuotaDto> depasses(@RequestParam int annee) {
        return service.depasses(annee);
    }

    @PostMapping("/api/exploitations/{exploitationId}/quotas")
    @ResponseStatus(HttpStatus.CREATED)
    public QuotaDto definir(@PathVariable Long exploitationId, @Valid @RequestBody QuotaCreation demande) {
        return service.definir(exploitationId, demande);
    }
}
