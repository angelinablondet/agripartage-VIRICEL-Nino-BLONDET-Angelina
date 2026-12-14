package fr.lns.agripartage.model;

import fr.lns.agripartage.model.enums.UniteFacturation;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
public class Categorie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String libelle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private UniteFacturation unite;

    // Composition : un tarif n'existe pas sans sa catégorie.
    @OneToMany(mappedBy = "categorie", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("annee")
    private List<Tarif> tarifs = new ArrayList<>();

    protected Categorie() {
    }

    public Categorie(String libelle, UniteFacturation unite) {
        this.libelle = libelle;
        this.unite = unite;
    }

    public Tarif ajouterTarif(int annee, BigDecimal prixUnitaireHT, BigDecimal tauxMajoration) {
        if (tarifs.stream().anyMatch(t -> t.getAnnee() == annee)) {
            throw new IllegalStateException("Le tarif " + annee + " de " + libelle + " existe déjà");
        }
        Tarif tarif = new Tarif(this, annee, prixUnitaireHT, tauxMajoration);
        tarifs.add(tarif);
        return tarif;
    }

    public Tarif tarifPour(int annee) {
        return tarifs.stream()
                .filter(t -> t.getAnnee() == annee)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Aucun tarif " + annee + " pour la catégorie " + libelle));
    }

    public Long getId() { return id; }
    public String getLibelle() { return libelle; }
    public UniteFacturation getUnite() { return unite; }
    public List<Tarif> getTarifs() { return Collections.unmodifiableList(tarifs); }
}
