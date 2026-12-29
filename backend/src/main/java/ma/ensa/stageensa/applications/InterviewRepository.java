package ma.ensa.stageensa.applications;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface InterviewRepository extends JpaRepository<Interview, Long> {
    Optional<Interview> findByApplicationId(Long applicationId);
    List<Interview> findByApplicationIdIn(List<Long> applicationIds);
}
