package ma.ensa.stageensa.applications;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface InterviewHistoryRepository extends JpaRepository<InterviewHistory, Long> {
    List<InterviewHistory> findByInterviewApplicationIdOrderByRevision(Long applicationId);
}
