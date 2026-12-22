package ma.ensa.stageensa.accounts;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import ma.ensa.stageensa.referentials.AnneeUniversitaire;
import ma.ensa.stageensa.referentials.Filiere;

@Entity
@Table(
    name = "inscription_universitaire",
    uniqueConstraints = @UniqueConstraint(columnNames = {"etudiant_id", "annee_universitaire_id"})
)
public class InscriptionUniversitaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "filiere_id", nullable = false)
    private Filiere filiere;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "annee_universitaire_id", nullable = false)
    private AnneeUniversitaire anneeUniversitaire;

    @Column(name = "annee_etude", nullable = false)
    private int anneeEtude;

    @Column(name = "est_derniere_annee", nullable = false)
    private boolean estDerniereAnnee;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected InscriptionUniversitaire() {}

    public InscriptionUniversitaire(
            Etudiant etudiant,
            Filiere filiere,
            AnneeUniversitaire anneeUniversitaire,
            int anneeEtude,
            boolean estDerniereAnnee,
            Instant createdAt) {
        this.etudiant = etudiant;
        this.filiere = filiere;
        this.anneeUniversitaire = anneeUniversitaire;
        this.anneeEtude = anneeEtude;
        this.estDerniereAnnee = estDerniereAnnee;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Etudiant getEtudiant() { return etudiant; }
    public Filiere getFiliere() { return filiere; }
    public AnneeUniversitaire getAnneeUniversitaire() { return anneeUniversitaire; }
    public int getAnneeEtude() { return anneeEtude; }
    public boolean isEstDerniereAnnee() { return estDerniereAnnee; }
}
