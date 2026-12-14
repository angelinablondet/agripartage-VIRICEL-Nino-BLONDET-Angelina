package fr.lns.agripartage.materiel;


import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Création d'un automoteur : le JSON attendu diffère de celui d'un outil attelé. */
@RestController
@RequestMapping("/api/automoteurs")
public class AutomoteurController {

    private final MaterielService service;

    public AutomoteurController(MaterielService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<MaterielDetail> creer(@Valid @RequestBody AutomoteurCreation demande) {
        MaterielDetail cree = service.creerAutomoteur(demande);
        return ResponseEntity.created(URI.create("/api/materiels/" + cree.id())).body(cree);
    }
}