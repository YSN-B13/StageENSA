package ma.ensa.stageensa.conventions;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ConventionConsentRepository extends JpaRepository<ConventionConsent, Long> {
    List<ConventionConsent> findByVersionIdOrderById(Long versionId);
}
