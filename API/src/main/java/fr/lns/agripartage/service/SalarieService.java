package fr.lns.agripartage.service;

import fr.lns.agripartage.model.Salarie;
import fr.lns.agripartage.repository.SalarieRepository;
import fr.lns.agripartage.web.dto.SalarieCreation;
import fr.lns.agripartage.web.dto.SalarieDto;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SalarieService {

    private final SalarieRepository salaries;

    public SalarieService(SalarieRepository salaries) {
        this.salaries = salaries;
    }

    @Transactional(readOnly = true)
    public List<SalarieDto> lister() {
        return salaries.findAllByOrderByMatricule().stream().map(SalarieDto::depuis).toList();
    }

    public SalarieDto creer(SalarieCreation demande) {
        if (salaries.existsByMatricule(demande.matricule())) {
            throw new IllegalStateException("Le matricule " + demande.matricule() + " est déjà utilisé");
        }
        Salarie salarie = new Salarie(demande.matricule(), demande.nom(), demande.prenom(),
                demande.dateEmbauche(), demande.poste(), demande.tauxHoraire());
        return SalarieDto.depuis(salaries.save(salarie));
    }

    /**
     * Le nouveau taux ne s'applique qu'aux bons saisis ensuite : chaque bon fige le taux
     * du chauffeur au moment de l'affectation (décision D1, docs/analyse/decisions.md).
     */
    public SalarieDto modifierTauxHoraire(Long id, BigDecimal nouveauTaux) {
        Salarie salarie = salaries.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Salarié", id));
        salarie.modifierTauxHoraire(nouveauTaux);   // entité managée : enregistrée en fin de transaction
        return SalarieDto.depuis(salarie);
    }
}
