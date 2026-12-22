package ma.ensa.stageensa.audit;

import java.time.Instant;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit")
@PreAuthorize("hasRole('COORDINATEUR')")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public Page<AuditItem> list(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(name = "entiteType", required = false) String entiteType,
            @RequestParam(name = "decision", required = false) String decision,
            @PageableDefault(size = 20) Pageable pageable) {
        return auditService.list(user.getCompteId(), entiteType, decision, pageable)
                .map(h -> new AuditItem(h.getId(), h.getEntiteType(), h.getEntiteId(), h.getDecision(),
                        h.getMotif(), h.getAuteurCompteId(), h.getCreatedAt()));
    }

    public record AuditItem(Long id, String entiteType, Long entiteId, String decision, String motif,
                            Long auteurCompteId, Instant createdAt) {}
}
