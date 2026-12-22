package ma.ensa.stageensa.notifications;

import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutbox, Long> {
    boolean existsByDedupKey(String dedupKey);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<NotificationOutbox> findTop20ByStatutOrderByCreatedAtAscIdAsc(NotificationOutbox.StatutOutbox statut);
}
