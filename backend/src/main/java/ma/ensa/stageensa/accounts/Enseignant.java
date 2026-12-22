package ma.ensa.stageensa.accounts;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "enseignant")
public class Enseignant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compte_id", nullable = false, unique = true)
    private Compte compte;

    @Column(length = 120)
    private String specialite;

    @Column(length = 120)
    private String departement;

    protected Enseignant() {}

    public Enseignant(Compte compte, String specialite, String departement) {
        this.compte = compte;
        this.specialite = specialite;
        this.departement = departement;
    }

    public Long getId() { return id; }
    public Compte getCompte() { return compte; }
    public String getSpecialite() { return specialite; }
    public void setSpecialite(String specialite) { this.specialite = specialite; }
    public String getDepartement() { return departement; }
    public void setDepartement(String departement) { this.departement = departement; }
}
