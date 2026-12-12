package ma.ensa.stageensa.health;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HealthProbeRepository extends JpaRepository<HealthProbeEntity, Long> {
}
