package fr.lns.agripartage.web;

import fr.lns.agripartage.service.CategorieService;
import fr.lns.agripartage.web.dto.CategorieCreation;
import fr.lns.agripartage.web.dto.CategorieDto;
import fr.lns.agripartage.web.dto.TarifCreation;
import fr.lns.agripartage.web.dto.TarifDto;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
public class CategorieController {

    private final CategorieService service;

    public CategorieController(CategorieService service) {
        this.service = service;
    }

    @GetMapping
    public List<CategorieDto> lister() {
        return service.lister();
    }

    @PostMapping
    public ResponseEntity<CategorieDto> creer(@Valid @RequestBody CategorieCreation demande) {
        CategorieDto creee = service.creer(demande);
        return ResponseEntity.created(URI.create("/api/categories/" + creee.id())).body(creee);
    }

    @GetMapping("/{id}/tarifs")
    public List<TarifDto> historique(@PathVariable Long id) {
        return service.historique(id);
    }

    @PostMapping("/{id}/tarifs")
    public ResponseEntity<TarifDto> ajouterTarif(@PathVariable Long id,
                                                 @Valid @RequestBody TarifCreation demande) {
        TarifDto tarif = service.ajouterTarif(id, demande);
        return ResponseEntity.created(URI.create("/api/categories/" + id + "/tarifs")).body(tarif);
    }
}
