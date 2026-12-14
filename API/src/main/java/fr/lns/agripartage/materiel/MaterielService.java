package fr.lns.agripartage.materiel;

import fr.lns.agripartage.exploitation.Agriculteur;
import fr.lns.agripartage.exploitation.AgriculteurRepository;
import fr.lns.agripartage.model.Categorie;
import fr.lns.agripartage.model.enums.EtatMateriel;
import fr.lns.agripartage.repository.CategorieRepository;
import fr.lns.agripartage.service.RessourceIntrouvableException;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class MaterielService {

    private final MaterielRepository materiels;
    private final CategorieRepository categories;
    private final AgriculteurRepository agriculteurs;

    public MaterielService(MaterielRepository materiels, CategorieRepository categories,
                           AgriculteurRepository agriculteurs) {
        this.materiels = materiels;
        this.categories = categories;
        this.agriculteurs = agriculteurs;
    }

    /** Liste des deux familles ; filtrée par état si {@code etat} n'est pas nul. */
    @Transactional(readOnly = true)
    public List<MaterielDetail> lister(EtatMateriel etat) {
        List<Materiel> liste = (etat == null) ? materiels.findAll() : materiels.findByEtat(etat);
        return liste.stream()
                .sorted(Comparator.comparing(Materiel::getNumeroInventaire))
                .map(MaterielDetail::depuis)
                .toList();
    }

    @Transactional(readOnly = true)
    public MaterielDetail detail(Long id) {
        return MaterielDetail.depuis(charger(id));
    }

    public MaterielDetail creerAutomoteur(AutomoteurCreation d) {
        verifierNumeroLibre(d.numeroInventaire());
        Automoteur automoteur = new Automoteur(d.numeroInventaire(), d.designation(), d.marque(),
                d.modele(), d.dateAchat(), d.prixAchat(), chargerCategorie(d.categorieId()),
                chargerResponsable(d.responsableId()), d.puissanceCh(), d.compteurHoraire(),
                d.immatriculation());
        return MaterielDetail.depuis(materiels.save(automoteur));
    }

    public MaterielDetail creerOutilAttele(OutilAtteleCreation d) {
        verifierNumeroLibre(d.numeroInventaire());
        OutilAttele outil = new OutilAttele(d.numeroInventaire(), d.designation(), d.marque(),
                d.modele(), d.dateAchat(), d.prixAchat(), chargerCategorie(d.categorieId()),
                chargerResponsable(d.responsableId()), d.largeurTravailM(),
                d.puissanceMiniTracteurCh());
        return MaterielDetail.depuis(materiels.save(outil));
    }

    /** Refus (IllegalStateException -> 409) si le matériel est réformé : règle dans l'entité. */
    public MaterielDetail changerEtat(Long id, EtatMateriel nouvelEtat) {
        Materiel materiel = charger(id);
        materiel.changerEtat(nouvelEtat);   // entité managée : enregistrée en fin de transaction
        return MaterielDetail.depuis(materiel);
    }

    public MaterielDetail changerResponsable(Long id, Long agriculteurId) {
        Materiel materiel = charger(id);
        materiel.changerResponsable(chargerResponsable(agriculteurId));
        return MaterielDetail.depuis(materiel);
    }

    private void verifierNumeroLibre(String numeroInventaire) {
        if (materiels.existsByNumeroInventaire(numeroInventaire)) {
            throw new IllegalStateException("Le numéro d'inventaire " + numeroInventaire + " est déjà utilisé");
        }
    }

    private Materiel charger(Long id) {
        return materiels.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Matériel", id));
    }

    private Categorie chargerCategorie(Long id) {
        return categories.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Catégorie", id));
    }

    private Agriculteur chargerResponsable(Long id) {
        return agriculteurs.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Agriculteur", id));
    }
}