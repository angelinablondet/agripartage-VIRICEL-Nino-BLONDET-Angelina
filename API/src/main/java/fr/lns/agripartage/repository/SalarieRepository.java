package fr.lns.agripartage.repository;

import fr.lns.agripartage.model.Salarie;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalarieRepository extends JpaRepository<Salarie, Long> {

    boolean existsByMatricule(String matricule);

    List<Salarie> findAllByOrderByMatricule();
}
