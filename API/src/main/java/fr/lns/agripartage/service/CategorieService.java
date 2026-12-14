package fr.lns.agripartage.service;

import fr.lns.agripartage.model.Categorie;
import fr.lns.agripartage.model.Tarif;
import fr.lns.agripartage.repository.CategorieRepository;
import fr.lns.agripartage.web.dto.CategorieCreation;
import fr.lns.agripartage.web.dto.CategorieDto;
import fr.lns.agripartage.web.dto.TarifCreation;
import fr.lns.agripartage.web.dto.TarifDto;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategorieService {

    private final CategorieRepository categories;

    public CategorieService(CategorieRepository categories) {
        this.categories = categories;
    }

    /** Toutes les catégories, avec le tarif de l'année en cours. */
    @Transactional(readOnly = true)
    public List<CategorieDto> lister() {
        int anneeEnCours = LocalDate.now().getYear();
        return categories.findAll().stream()
                .map(c -> CategorieDto.depuis(c, anneeEnCours))
                .toList();
    }

    public CategorieDto creer(CategorieCreation demande) {
        if (categories.existsByLibelle(demande.libelle())) {
            throw new IllegalStateException("La catégorie " + demande.libelle() + " existe déjà");
        }
        Categorie categorie = categories.save(new Categorie(demande.libelle(), demande.unite()));
        return CategorieDto.depuis(categorie, LocalDate.now().getYear());
    }

    /** Historique des tarifs, du plus ancien au plus récent. */
    @Transactional(readOnly = true)
    public List<TarifDto> historique(Long categorieId) {
        return charger(categorieId).getTarifs().stream().map(TarifDto::depuis).toList();
    }

    public TarifDto ajouterTarif(Long categorieId, TarifCreation demande) {
        Categorie categorie = charger(categorieId);
        // La règle « un seul tarif par année » est vérifiée par l'entité (IllegalStateException → 409).
        Tarif tarif = categorie.ajouterTarif(demande.annee(), demande.prixUnitaireHT(),
                demande.tauxMajoration());
        return TarifDto.depuis(tarif);   // enregistré par cascade à la fin de la transaction
    }

    private Categorie charger(Long id) {
        return categories.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Catégorie", id));
    }
}
