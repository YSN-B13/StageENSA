package ma.ensa.stageensa.referentials;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "competence")
public class Competence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String libelle;

    protected Competence() {}

    public Competence(String libelle) {
        this.libelle = libelle;
    }

    public Long getId() { return id; }
    public String getLibelle() { return libelle; }
}
