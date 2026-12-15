package fr.lns.agripartage.reservation;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/materiels/{id}/reservations : le planning d'un seul matériel. */
@RestController
@RequestMapping("/api/materiels")
public class MaterielReservationController {

    private final ReservationService service;

    public MaterielReservationController(ReservationService service) {
        this.service = service;
    }

    @GetMapping("/{id}/reservations")
    public List<ReservationDto> reservationsDuMateriel(@PathVariable Long id) {
        return service.reservationsDuMateriel(id);
    }
}
