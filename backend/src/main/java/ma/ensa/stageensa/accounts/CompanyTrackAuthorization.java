package ma.ensa.stageensa.accounts;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "entreprise_filiere", uniqueConstraints = @UniqueConstraint(columnNames = {"entreprise_id","filiere_id"}))
public class CompanyTrackAuthorization {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "entreprise_id", nullable = false)
    private Long entrepriseId;
    @Column(name = "filiere_id", nullable = false)
    private Long filiereId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Entreprise.StatutValidation statut;
    @Column(nullable = false, length = 16)
    private String origine;
    @Column(name = "decide_par")
    private Long decidePar;
    @Column(length = 500)
    private String motif;
    @Column(name = "decide_le")
    private Instant decideLe;

    protected CompanyTrackAuthorization() {}
}
