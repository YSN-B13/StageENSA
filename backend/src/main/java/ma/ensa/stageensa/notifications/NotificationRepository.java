package ma.ensa.stageensa.notifications;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByDestinataireCompteIdOrderByCreatedAtDesc(Long compteId, Pageable pageable);
    Page<Notification> findByDestinataireCompteIdAndLuOrderByCreatedAtDesc(Long compteId, boolean lu, Pageable pageable);
    long countByDestinataireCompteIdAndLuFalse(Long compteId);
}
