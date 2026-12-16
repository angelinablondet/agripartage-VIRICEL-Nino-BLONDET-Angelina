package fr.lns.agripartage.atelier;

import fr.lns.agripartage.bon.BonDeTravail;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterventionRepository extends JpaRepository<Intervention, Long> {

    boolean existsByNumero(String numero);

    List<Intervention> findAllByOrderByDateDescNumeroDesc();

    List<Intervention> findByMaterielIdOrderByDateDescNumeroDesc(Long materielId);
    
    List<Intervention> findByBonOrigineInAndMontantFranchiseIsNotNullAndFactureIsNull(Collection<BonDeTravail> bons);
}
