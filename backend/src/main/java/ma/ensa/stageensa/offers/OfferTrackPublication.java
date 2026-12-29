package ma.ensa.stageensa.offers;

import jakarta.persistence.*;
import java.time.Instant;
import ma.ensa.stageensa.accounts.Entreprise;

@Entity
@Table(name = "offre_publication_filiere", uniqueConstraints = @UniqueConstraint(columnNames = {"offre_id","filiere_id","revision"}))
public class OfferTrackPublication {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "offre_id", nullable = false)
    private Long offreId;
    @Column(name = "filiere_id", nullable = false)
    private Long filiereId;
    @Column(nullable = false)
    private int revision;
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

    protected OfferTrackPublication() {}
}
