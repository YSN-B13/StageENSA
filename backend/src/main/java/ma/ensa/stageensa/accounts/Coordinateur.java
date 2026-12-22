package ma.ensa.stageensa.accounts;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import ma.ensa.stageensa.referentials.Filiere;

@Entity
@Table(name = "coordinateur")
public class Coordinateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compte_id", nullable = false, unique = true)
    private Compte compte;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "filiere_id", nullable = false)
    private Filiere filiere;

    protected Coordinateur() {}

    public Coordinateur(Compte compte, Filiere filiere) {
        this.compte = compte;
        this.filiere = filiere;
    }

    public Long getId() { return id; }
    public Compte getCompte() { return compte; }
    public Filiere getFiliere() { return filiere; }
}
