package fr.lns.agripartage.atelier;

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
@RequestMapping("/api/pieces")
public class PieceController {

    private final PieceService service;

    public PieceController(PieceService service) {
        this.service = service;
    }

    @GetMapping
    public List<PieceDto> lister() {
        return service.lister();
    }

    @PostMapping
    public ResponseEntity<PieceDto> creer(@Valid @RequestBody PieceCreation demande) {
        PieceDto cree = service.creer(demande);
        return ResponseEntity.created(URI.create("/api/pieces/" + cree.id())).body(cree);
    }

    @PatchMapping("/{id}/stock")
    public PieceDto reapprovisionner(@PathVariable Long id, @Valid @RequestBody Reapprovisionnement demande) {
        return service.reapprovisionner(id, demande.quantite());
    }
}
