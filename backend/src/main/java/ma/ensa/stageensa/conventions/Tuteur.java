package ma.ensa.stageensa.conventions;

import jakarta.persistence.*;
import ma.ensa.stageensa.accounts.Entreprise;

@Entity
@Table(name = "tuteur", uniqueConstraints = @UniqueConstraint(columnNames = {"entreprise_id", "email"}))
public class Tuteur {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entreprise_id")
    private Entreprise entreprise;
    @Column(nullable = false, length = 80)
    private String nom;
    @Column(nullable = false, length = 80)
    private String prenom;
    @Column(nullable = false, length = 190)
    private String email;
    @Column(nullable = false, length = 100)
    private String fonction;

    protected Tuteur() {}

    Tuteur(Entreprise entreprise, ConventionDtos.TutorInput data) {
        this.entreprise = entreprise;
        nom = data.nom().strip();
        prenom = data.prenom().strip();
        email = data.email().strip().toLowerCase(java.util.Locale.ROOT);
        fonction = data.fonction().strip();
    }

    public Long getId() { return id; }
    public Entreprise getEntreprise() { return entreprise; }
    public String getEmail() { return email; }
    public String getFonction() { return fonction; }
    public String getNomComplet() { return prenom + " " + nom; }
}
