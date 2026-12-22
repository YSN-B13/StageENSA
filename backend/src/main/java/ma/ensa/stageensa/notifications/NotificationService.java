package ma.ensa.stageensa.notifications;

import ma.ensa.stageensa.common.ClockProvider;
import ma.ensa.stageensa.common.ForbiddenException;
import ma.ensa.stageensa.common.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationOutboxRepository outboxRepository;
    private final ClockProvider clockProvider;

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationOutboxRepository outboxRepository,
            ClockProvider clockProvider) {
        this.notificationRepository = notificationRepository;
        this.outboxRepository = outboxRepository;
        this.clockProvider = clockProvider;
    }

    @Transactional
    public void notifyUser(Long compteId, String email, String typeEvenement, String titre, String message, String dedupKey) {
        notificationRepository.save(new Notification(
                compteId, typeEvenement, titre, message, clockProvider.now()));

        if (email != null && !email.isBlank()) {
            if (dedupKey == null || !outboxRepository.existsByDedupKey(dedupKey)) {
                outboxRepository.save(new NotificationOutbox(
                        dedupKey, email, "[StageENSA] " + titre, message, clockProvider.now()));
            }
        }
    }

    @Transactional(readOnly = true)
    public Page<Notification> listForUser(Long compteId, Boolean lu, Pageable pageable) {
        if (lu != null) {
            return notificationRepository.findByDestinataireCompteIdAndLuOrderByCreatedAtDesc(compteId, lu, pageable);
        }
        return notificationRepository.findByDestinataireCompteIdOrderByCreatedAtDesc(compteId, pageable);
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long compteId) {
        return notificationRepository.countByDestinataireCompteIdAndLuFalse(compteId);
    }

    @Transactional
    public Notification markAsRead(Long notificationId, Long compteId) {
        Notification notif = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("NOTIFICATION_NOT_FOUND", "Notification introuvable."));
        if (!notif.getDestinataireCompteId().equals(compteId)) {
            throw new ForbiddenException("NOTIFICATION_FORBIDDEN", "Vous ne pouvez pas modifier cette notification.");
        }
        notif.setLu(true);
        return notificationRepository.save(notif);
    }
}
