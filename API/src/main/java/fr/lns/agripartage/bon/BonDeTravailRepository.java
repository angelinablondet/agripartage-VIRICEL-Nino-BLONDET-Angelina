package fr.lns.agripartage.bon;

import fr.lns.agripartage.exploitation.Exploitation;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BonDeTravailRepository extends JpaRepository<BonDeTravail, Long> {

    boolean existsByNumero(String numero);

    /** Requête dérivée sur une association : bon.redacteur.exploitation, du début à la fin du mois. */
    List<BonDeTravail> findByRedacteurExploitationAndDateBetween(Exploitation exploitation,
                                                                 LocalDate debutMois, LocalDate finMois);

    List<BonDeTravail> findByFactureIsNullAndDateBetween(LocalDate debut, LocalDate fin);
}
