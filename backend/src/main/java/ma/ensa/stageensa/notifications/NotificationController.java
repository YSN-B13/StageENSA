package ma.ensa.stageensa.notifications;

import java.util.Map;
import java.time.Instant;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public Page<Notice> list(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Boolean lu,
            @PageableDefault(size = 20) Pageable pageable) {
        return notificationService.listForUser(user.getCompteId(), lu, pageable)
                .map(Notice::from);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal CustomUserDetails user) {
        return Map.of("unreadCount", notificationService.unreadCount(user.getCompteId()));
    }

    @PostMapping("/{id}/read")
    public Notice markAsRead(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails user) {
        return Notice.from(notificationService.markAsRead(id, user.getCompteId()));
    }

    public record Notice(Long id, String typeEvenement, String titre, String message, boolean lu, Instant createdAt) {
        static Notice from(Notification entity) {
            return new Notice(entity.getId(), entity.getTypeEvenement(), entity.getTitre(), entity.getMessage(),
                    entity.isLu(), entity.getCreatedAt());
        }
    }
}
