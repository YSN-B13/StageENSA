package ma.ensa.stageensa.accounts;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "entreprise")
public class Entreprise {

    public enum StatutValidation { EN_ATTENTE, VALIDEE, REFUSEE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compte_id", nullable = false, unique = true)
    private Compte compte;

    @Column(name = "raison_sociale", nullable = false, length = 150)
    private String raisonSociale;

    @Column(nullable = false, length = 100)
    private String secteur;

    @Column(nullable = false, length = 80)
    private String ville;

    @Column(name = "responsable_nom", nullable = false, length = 120)
    private String responsableNom;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_validation", nullable = false, length = 20)
    private StatutValidation statutValidation = StatutValidation.EN_ATTENTE;

    @Column(name = "motif_refus", length = 500)
    private String motifRefus;

    protected Entreprise() {}

    public Entreprise(Compte compte, String raisonSociale, String secteur, String ville, String responsableNom) {
        this.compte = compte;
        this.raisonSociale = raisonSociale;
        this.secteur = secteur;
        this.ville = ville;
        this.responsableNom = responsableNom;
    }

    public Long getId() { return id; }
    public Compte getCompte() { return compte; }
    public String getRaisonSociale() { return raisonSociale; }
    public void setRaisonSociale(String raisonSociale) { this.raisonSociale = raisonSociale; }
    public String getSecteur() { return secteur; }
    public void setSecteur(String secteur) { this.secteur = secteur; }
    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }
    public String getResponsableNom() { return responsableNom; }
    public void setResponsableNom(String responsableNom) { this.responsableNom = responsableNom; }
    public StatutValidation getStatutValidation() { return statutValidation; }
    public void setStatutValidation(StatutValidation statutValidation) { this.statutValidation = statutValidation; }
    public String getMotifRefus() { return motifRefus; }
    public void setMotifRefus(String motifRefus) { this.motifRefus = motifRefus; }
}
