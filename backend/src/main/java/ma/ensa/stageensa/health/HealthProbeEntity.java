package ma.ensa.stageensa.health;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Entité technique minimale pour vérifier JPA et les transactions en Phase 0.
 */
@Entity
@Table(name = "phase0_health_probe")
public class HealthProbeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String status;

    private Instant checkedAt;

    protected HealthProbeEntity() {
    }

    public HealthProbeEntity(String status, Instant checkedAt) {
        this.status = status;
        this.checkedAt = checkedAt;
    }

    public Long getId() {
        return id;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }
}
