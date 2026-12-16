package fr.lns.agripartage.facture;

import fr.lns.agripartage.atelier.Intervention;
import fr.lns.agripartage.bon.BonDeTravail;
import fr.lns.agripartage.exploitation.Exploitation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Facture mensuelle d'une exploitation : elle regroupe les bons du mois et les franchises de casse. */
@Entity
public class Facture {

    private static final BigDecimal TAUX_TVA = new BigDecimal("0.20");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 9)
    private String numero;   // AAAA-NNNN

    @Column(nullable = false)
    private LocalDate dateEmission;

    @Column(nullable = false)
    private LocalDate moisFacture;   // 1er jour du mois facturé (ex. 2026-08-01)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatutFacture statut = StatutFacture.EMISE;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "exploitation_id", nullable = false)
    private Exploitation exploitation;

    // Côté « inverse » : c'est BonDeTravail.facture qui écrit la clé étrangère.
    @OneToMany(mappedBy = "facture")
    private List<BonDeTravail> bons = new ArrayList<>();

    @OneToMany(mappedBy = "facture")
    private List<Intervention> franchises = new ArrayList<>();

    protected Facture() {
        // réservé à JPA
    }

    public Facture(String numero, LocalDate dateEmission, Exploitation exploitation, YearMonth mois) {
        if (dateEmission == null || exploitation == null || mois == null) {
            throw new IllegalArgumentException("La date d'émission, l'exploitation et le mois sont obligatoires");
        }
        if (numero == null || !numero.matches("\\d{4}-\\d{4}")) {
            throw new IllegalArgumentException("Numéro attendu au format AAAA-NNNN : " + numero);
        }
        if (Integer.parseInt(numero.substring(0, 4)) != dateEmission.getYear()) {
            throw new IllegalArgumentException("L'année du numéro doit être celle de l'émission");
        }
        this.numero = numero;
        this.dateEmission = dateEmission;
        this.exploitation = exploitation;
        this.moisFacture = mois.atDay(1);
    }

    public void ajouterBon(BonDeTravail bon) {
        if (bon.estFacture()) {
            throw new IllegalStateException("Le bon " + bon.getNumero() + " est déjà facturé");
        }
        if (!concerneMonExploitation(bon.getRedacteur().getExploitation())) {
            throw new IllegalArgumentException("Le bon " + bon.getNumero()
                    + " appartient à une autre exploitation");
        }
        if (!YearMonth.from(bon.getDate()).equals(getMois())) {
            throw new IllegalArgumentException("Le bon " + bon.getNumero()
                    + " n'est pas du mois facturé");
        }
        bons.add(bon);          // côté inverse
        bon.facturerSur(this);  // côté propriétaire (écrit en base)
    }

    public void ajouterFranchise(Intervention casse) {
        if (casse.getMontantFranchise() == null) {
            throw new IllegalStateException("Aucune franchise sur l'intervention " + casse.getNumero());
        }
        if (casse.estRefacturee()) {
            throw new IllegalStateException("La franchise " + casse.getNumero() + " est déjà facturée");
        }
        if (!concerneMonExploitation(casse.getBonOrigine().getRedacteur().getExploitation())) {
            throw new IllegalStateException("La casse n'a pas eu lieu chez cette exploitation");
        }
        franchises.add(casse);
        casse.facturerSur(this);
    }

    /** Compare des identifiants (et non des références) : Hibernate peut renvoyer un proxy. */
    private boolean concerneMonExploitation(Exploitation autre) {
        if (autre == exploitation) {
            return true;
        }
        return autre != null && autre.getId() != null && autre.getId().equals(exploitation.getId());
    }

    public BigDecimal totalHT() {
        BigDecimal bonsHT = bons.stream()
                .map(BonDeTravail::montantHT)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal franchisesHT = franchises.stream()
                .map(Intervention::getMontantFranchise)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return bonsHT.add(franchisesHT).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal tva() {
        return totalHT().multiply(TAUX_TVA).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal totalTTC() {
        return totalHT().add(tva());   // TTC = HT + TVA arrondie : pas d'écart d'un centime
    }

    public LocalDate dateEcheance() {
        return dateEmission.plusDays(30);   // calculée, jamais stockée
    }

    public void marquerPayee() {
        if (statut == StatutFacture.PAYEE) {
            throw new IllegalStateException("La facture " + numero + " est déjà payée");
        }
        statut = StatutFacture.PAYEE;
    }

    /** La date du jour est passée en paramètre : on peut tester sans attendre 30 jours. */
    public void marquerEnRetard(LocalDate aujourdHui) {
        if (statut == StatutFacture.EMISE && aujourdHui.isAfter(dateEcheance())) {
            statut = StatutFacture.EN_RETARD;
        }
    }

    public Long getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public LocalDate getDateEmission() {
        return dateEmission;
    }

    public LocalDate getMoisFacture() {
        return moisFacture;
    }

    public YearMonth getMois() {
        return YearMonth.from(moisFacture);
    }

    public StatutFacture getStatut() {
        return statut;
    }

    public Exploitation getExploitation() {
        return exploitation;
    }

    public List<BonDeTravail> getBons() {
        return Collections.unmodifiableList(bons);
    }

    public List<Intervention> getFranchises() {
        return Collections.unmodifiableList(franchises);
    }
}
