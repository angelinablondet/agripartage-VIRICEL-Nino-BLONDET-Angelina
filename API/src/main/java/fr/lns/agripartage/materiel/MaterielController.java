package fr.lns.agripartage.materiel;

import fr.lns.agripartage.model.enums.EtatMateriel;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/materiels")
public class MaterielController {

    private final MaterielService service;

    public MaterielController(MaterielService service) {
        this.service = service;
    }

    @GetMapping
    public List<MaterielDetail> lister(@RequestParam(required = false) EtatMateriel etat) {
        return service.lister(etat);
    }

    @GetMapping("/{id}")
    public MaterielDetail detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PatchMapping("/{id}/etat")
    public MaterielDetail changerEtat(@PathVariable Long id, @Valid @RequestBody EtatModification demande) {
        return service.changerEtat(id, demande.etat());
    }

    @PutMapping("/{id}/responsable/{agriculteurId}")
    public MaterielDetail changerResponsable(@PathVariable Long id, @PathVariable Long agriculteurId) {
        return service.changerResponsable(id, agriculteurId);
    }
}