package fr.lns.agripartage.reservation;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.lns.agripartage.commun.RessourceIntrouvableException;
import fr.lns.agripartage.securite.SecurityConfig;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ReservationController.class, MaterielReservationController.class})
@Import(SecurityConfig.class)
@WithMockUser(roles = "GESTION")
class ReservationControllerTest {

    private static ReservationDto reservation(Long id, StatutReservation statut) {
        return new ReservationDto(id, 1L, "MOI-01", "Moissonneuse-batteuse", 1L, "Jean Peyrat",
                LocalDateTime.of(2026, 8, 1, 9, 0), LocalDateTime.of(2026, 8, 13, 7, 0),
                LocalDateTime.of(2026, 8, 14, 20, 0), new BigDecimal("37.00"), statut, BigDecimal.ZERO);
    }

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReservationService service;

    @Test
    void demander_renvoie_201_et_la_location() throws Exception {
        given(service.demander(any())).willReturn(reservation(1L, StatutReservation.DEMANDEE));

        mvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content("""
                        {"materielId":1,"demandeurId":1,
                         "debut":"2026-08-13T07:00:00","fin":"2026-08-14T20:00:00"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/reservations/1"))
                .andExpect(jsonPath("$.statut").value("DEMANDEE"))
                .andExpect(jsonPath("$.numeroInventaire").value("MOI-01"));
    }

    @Test
    void une_demande_sans_dates_renvoie_400() throws Exception {
        mvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"materielId\":1,\"demandeurId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("debut")));
    }

    @Test
    void une_periode_incoherente_renvoie_400() throws Exception {
        given(service.demander(any())).willThrow(new IllegalArgumentException("La fin doit être postérieure au début"));

        mvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content("""
                        {"materielId":1,"demandeurId":1,
                         "debut":"2026-08-14T20:00:00","fin":"2026-08-13T07:00:00"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "RESPONSABLE")
    void confirmer_renvoie_200() throws Exception {
        given(service.confirmer(1L)).willReturn(reservation(1L, StatutReservation.CONFIRMEE));

        mvc.perform(post("/api/reservations/1/confirmer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("CONFIRMEE"));
    }

    @Test
    @WithMockUser(roles = "RESPONSABLE")
    void confirmer_en_conflit_renvoie_409_avec_le_detail() throws Exception {
        given(service.confirmer(2L)).willThrow(new IllegalStateException(
                "Chevauchement avec une réservation confirmée du 2026-08-13T07:00 au 2026-08-14T20:00"));

        mvc.perform(post("/api/reservations/2/confirmer"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Action impossible"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Chevauchement")));
    }

    @Test
    void annuler_renvoie_200_puis_409_si_deja_annulee() throws Exception {
        given(service.annuler(1L)).willReturn(reservation(1L, StatutReservation.ANNULEE));
        given(service.annuler(2L)).willThrow(new IllegalStateException("La réservation est déjà annulée"));

        mvc.perform(post("/api/reservations/1/annuler"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULEE"));
        mvc.perform(post("/api/reservations/2/annuler")).andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "RESPONSABLE")
    void une_reservation_inconnue_renvoie_404() throws Exception {
        given(service.confirmer(99L)).willThrow(new RessourceIntrouvableException("Réservation", 99L));

        mvc.perform(post("/api/reservations/99/confirmer"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Réservation 99 introuvable"));
    }

    @Test
    void lister_avec_filtres() throws Exception {
        given(service.lister(eq(1L), eq(StatutReservation.CONFIRMEE), any(), any()))
                .willReturn(List.of(reservation(1L, StatutReservation.CONFIRMEE)));

        mvc.perform(get("/api/reservations").param("materiel", "1").param("statut", "CONFIRMEE")
                        .param("du", "2026-08-01T00:00:00").param("au", "2026-09-01T00:00:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].statut").value("CONFIRMEE"));
    }

    @Test
    void les_reservations_d_un_materiel() throws Exception {
        given(service.reservationsDuMateriel(1L)).willReturn(List.of(reservation(1L, StatutReservation.DEMANDEE)));
        given(service.reservationsDuMateriel(99L)).willThrow(new RessourceIntrouvableException("Matériel", 99L));

        mvc.perform(get("/api/materiels/1/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].materielId").value(1));
        mvc.perform(get("/api/materiels/99/reservations")).andExpect(status().isNotFound());
    }
}
