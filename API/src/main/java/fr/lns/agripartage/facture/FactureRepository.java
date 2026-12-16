package fr.lns.agripartage.facture;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FactureRepository extends JpaRepository<Facture, Long> {

    Optional<Facture> findByNumero(String numero);

    boolean existsByNumero(String numero);

    List<Facture> findByStatut(StatutFacture statut);

    /** Dernier numéro d'une année : le préfixe est « 2026-% » (les numéros sont complétés de zéros). */
    @Query("select max(f.numero) from Facture f where f.numero like :prefixe")
    Optional<String> dernierNumero(@Param("prefixe") String prefixe);

    /** Version à indicateurs : aucun paramètre nul n'est envoyé à la base. */
    @Query("""
            select f from Facture f
            where (:toutesExploitations = true or f.exploitation.id = :exploitationId)
            and (:tousStatuts = true or f.statut = :statut)
            order by f.numero""")
    List<Facture> rechercherBrut(@Param("toutesExploitations") boolean toutesExploitations,
                                 @Param("exploitationId") Long exploitationId,
                                 @Param("tousStatuts") boolean tousStatuts,
                                 @Param("statut") StatutFacture statut);

    /** Factures triées par numéro ; chaque filtre est facultatif (null = pas de filtre). */
    default List<Facture> rechercher(Long exploitationId, StatutFacture statut) {
        return rechercherBrut(exploitationId == null, exploitationId == null ? 0L : exploitationId,
                statut == null, statut == null ? StatutFacture.EMISE : statut);
    }
}
