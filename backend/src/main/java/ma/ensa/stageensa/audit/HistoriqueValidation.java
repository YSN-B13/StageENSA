package ma.ensa.stageensa.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "historique_validation")
public class HistoriqueValidation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entite_type", nullable = false, length = 40)
    private String entiteType;

    @Column(name = "entite_id", nullable = false)
    private Long entiteId;

    @Column(nullable = false, length = 30)
    private String decision;

    @Column(length = 500)
    private String motif;

    @Column(name = "auteur_compte_id", nullable = false)
    private Long auteurCompteId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected HistoriqueValidation() {}

    public HistoriqueValidation(String entiteType, Long entiteId, String decision, String motif,
                                Long auteurCompteId, Instant createdAt) {
        this.entiteType = entiteType;
        this.entiteId = entiteId;
        this.decision = decision;
        this.motif = motif;
        this.auteurCompteId = auteurCompteId;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getEntiteType() { return entiteType; }
    public Long getEntiteId() { return entiteId; }
    public String getDecision() { return decision; }
    public String getMotif() { return motif; }
    public Long getAuteurCompteId() { return auteurCompteId; }
    public Instant getCreatedAt() { return createdAt; }
}
