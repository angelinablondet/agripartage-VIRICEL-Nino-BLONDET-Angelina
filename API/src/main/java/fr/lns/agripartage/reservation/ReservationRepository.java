package fr.lns.agripartage.reservation;

import fr.lns.agripartage.materiel.Materiel;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    LocalDateTime DEBUT_DES_TEMPS = LocalDateTime.of(1900, 1, 1, 0, 0);
    LocalDateTime FIN_DES_TEMPS = LocalDateTime.of(2999, 12, 31, 23, 59);

    /** Réservations d'un matériel, dans un statut donné, qui chevauchent [debut, fin[ (hors la n°id). */
    @Query("""
            select r from Reservation r
            where r.materiel = :materiel and r.statut = :statut
            and r.id <> :id and r.debut < :fin and r.fin > :debut""")
    List<Reservation> chevauchements(@Param("materiel") Materiel materiel,
                                     @Param("statut") StatutReservation statut,
                                     @Param("id") Long id,
                                     @Param("debut") LocalDateTime debut,
                                     @Param("fin") LocalDateTime fin);

    /** Version à indicateurs : aucun paramètre nul n'est envoyé à la base. */
    @Query("""
            select r from Reservation r
            where (:tousMateriels = true or r.materiel.id = :materielId)
            and (:tousStatuts = true or r.statut = :statut)
            and r.fin > :du and r.debut < :au
            order by r.debut, r.id""")
    List<Reservation> planningBrut(@Param("tousMateriels") boolean tousMateriels,
                                   @Param("materielId") Long materielId,
                                   @Param("tousStatuts") boolean tousStatuts,
                                   @Param("statut") StatutReservation statut,
                                   @Param("du") LocalDateTime du,
                                   @Param("au") LocalDateTime au);

    /** Planning trié par début ; chaque filtre est facultatif (null = pas de filtre). */
    default List<Reservation> planning(Long materielId, StatutReservation statut,
                                       LocalDateTime du, LocalDateTime au) {
        return planningBrut(materielId == null, materielId == null ? 0L : materielId,
                statut == null, statut == null ? StatutReservation.DEMANDEE : statut,
                du == null ? DEBUT_DES_TEMPS : du, au == null ? FIN_DES_TEMPS : au);
    }
}
