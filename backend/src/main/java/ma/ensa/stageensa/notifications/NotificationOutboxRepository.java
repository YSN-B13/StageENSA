package ma.ensa.stageensa.notifications;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutbox, Long> {
    boolean existsByDedupKey(String dedupKey);

    @Query("select o.id from NotificationOutbox o where o.statut = :statut order by o.createdAt, o.id")
    List<Long> findPendingIds(NotificationOutbox.StatutOutbox statut, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from NotificationOutbox o where o.id = :id")
    Optional<NotificationOutbox> findForDispatch(Long id);
}
