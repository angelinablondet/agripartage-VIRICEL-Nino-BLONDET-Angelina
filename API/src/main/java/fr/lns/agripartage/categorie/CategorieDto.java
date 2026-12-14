package fr.lns.agripartage.categorie;

/** Catégorie avec le tarif de l'année demandée ({@code null} si cette année n'est pas encore tarifée). */
public record CategorieDto(Long id, String libelle, UniteFacturation unite, TarifDto tarifAnnee) {

    public static CategorieDto depuis(Categorie c, int annee) {
        TarifDto tarif = c.getTarifs().stream()
                .filter(t -> t.getAnnee() == annee)
                .findFirst()
                .map(TarifDto::depuis)
                .orElse(null);
        return new CategorieDto(c.getId(), c.getLibelle(), c.getUnite(), tarif);
    }
}
