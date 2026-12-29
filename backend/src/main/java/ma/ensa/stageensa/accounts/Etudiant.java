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
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;
import ma.ensa.stageensa.referentials.Competence;

@Entity
@Table(name = "etudiant")
public class Etudiant {
    public enum Validation { EN_ATTENTE, VALIDE, REFUSE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compte_id", nullable = false, unique = true)
    private Compte compte;

    @Column(name = "numero_etudiant", nullable = false, unique = true, length = 40)
    private String numeroEtudiant;

    @Column(name = "cv_path", length = 255)
    private String cvPath;

    @Column(name = "cv_original_name", length = 255)
    private String cvOriginalName;

    @Column(name = "liens_pro", length = 500)
    private String liensPro;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_validation", nullable = false, length = 16)
    private Validation statutValidation = Validation.VALIDE;
    @Column(name = "motif_validation", length = 500)
    private String motifValidation;
    @Column(name = "cycle_validation", nullable = false)
    private int cycleValidation = 1;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "etudiant_competence",
        joinColumns = @JoinColumn(name = "etudiant_id"),
        inverseJoinColumns = @JoinColumn(name = "competence_id")
    )
    private Set<Competence> competences = new HashSet<>();

    protected Etudiant() {}

    public Etudiant(Compte compte, String numeroEtudiant) {
        this.compte = compte;
        this.numeroEtudiant = numeroEtudiant;
    }

    Etudiant(Compte compte, String numeroEtudiant, Validation statutValidation) {
        this(compte, numeroEtudiant);
        this.statutValidation = statutValidation;
    }

    public Validation getStatutValidation() { return statutValidation; }
    public String getMotifValidation() { return motifValidation; }
    int getCycleValidation() { return cycleValidation; }

    void recordValidation(String refusal) {
        statutValidation = refusal == null ? Validation.VALIDE : Validation.REFUSE;
        motifValidation = refusal;
    }

    void resubmitValidation() {
        statutValidation = Validation.EN_ATTENTE;
        motifValidation = null;
        cycleValidation++;
    }

    public Long getId() { return id; }
    public Compte getCompte() { return compte; }
    public String getNumeroEtudiant() { return numeroEtudiant; }
    public String getCvPath() { return cvPath; }
    public void setCvPath(String cvPath) { this.cvPath = cvPath; }
    public String getCvOriginalName() { return cvOriginalName; }
    public void setCvOriginalName(String cvOriginalName) { this.cvOriginalName = cvOriginalName; }
    public String getLiensPro() { return liensPro; }
    public void setLiensPro(String liensPro) { this.liensPro = liensPro; }
    public Set<Competence> getCompetences() { return competences; }
}
