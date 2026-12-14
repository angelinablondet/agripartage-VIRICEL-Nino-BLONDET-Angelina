package fr.lns.agripartage.materiel;

import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Création d'un outil attelé (charrue, semoir…). */
@RestController
@RequestMapping("/api/outils-atteles")
public class OutilAtteleController {

    private final MaterielService service;

    public OutilAtteleController(MaterielService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<MaterielDetail> creer(@Valid @RequestBody OutilAtteleCreation demande) {
        MaterielDetail cree = service.creerOutilAttele(demande);
        return ResponseEntity.created(URI.create("/api/materiels/" + cree.id())).body(cree);
    }
}