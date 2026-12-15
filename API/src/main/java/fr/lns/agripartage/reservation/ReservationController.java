package fr.lns.agripartage.reservation;

import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @GetMapping
    public List<ReservationDto> lister(
            @RequestParam(name = "materiel", required = false) Long materielId,
            @RequestParam(required = false) StatutReservation statut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime au) {
        return service.lister(materielId, statut, du, au);
    }

    @PostMapping
    public ResponseEntity<ReservationDto> demander(@Valid @RequestBody ReservationDemande demande) {
        ReservationDto cree = service.demander(demande);
        return ResponseEntity.created(URI.create("/api/reservations/" + cree.id())).body(cree);
    }

    @PostMapping("/{id}/confirmer")
    public ReservationDto confirmer(@PathVariable Long id) {
        return service.confirmer(id);
    }

    @PostMapping("/{id}/annuler")
    public ReservationDto annuler(@PathVariable Long id) {
        return service.annuler(id);
    }
}
