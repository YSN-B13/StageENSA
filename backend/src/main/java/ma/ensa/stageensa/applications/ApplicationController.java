package ma.ensa.stageensa.applications;

import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import ma.ensa.stageensa.offers.OfferDtos;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {
    private final ApplicationService applications;

    public ApplicationController(ApplicationService applications) {
        this.applications = applications;
    }

    @GetMapping
    public Page<ApplicationDtos.View> list(@AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) ApplicationStatus statut, @RequestParam(required = false) Long offreId,
            Pageable page) {
        return applications.list(user, statut, offreId, page);
    }

    @GetMapping("/{id}")
    public ApplicationDtos.View detail(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return applications.detail(id, user);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ETUDIANT')")
    public ApplicationDtos.View submit(@Valid @ModelAttribute ApplicationDtos.Submission data,
            @RequestParam("cv") MultipartFile cv, @RequestParam("lettreMotivation") MultipartFile letter,
            @AuthenticationPrincipal CustomUserDetails user) {
        return applications.submit(user, data, cv, letter);
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public ApplicationDtos.View review(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return applications.review(id, user);
    }

    @PostMapping("/{id}/interview")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public ApplicationDtos.View interview(@PathVariable Long id, @RequestBody @Valid ApplicationDtos.InterviewRequest data,
            @AuthenticationPrincipal CustomUserDetails user) {
        return applications.interview(id, user, data);
    }

    @PostMapping("/{id}/interview/reschedule")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public ApplicationDtos.View rescheduleInterview(@PathVariable Long id,
            @RequestBody @Valid ApplicationDtos.InterviewChange data, @AuthenticationPrincipal CustomUserDetails user) {
        return applications.rescheduleInterview(id, user, data);
    }

    @PostMapping("/{id}/interview/{action:cancel|complete|absent}")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public ApplicationDtos.View finishInterview(@PathVariable Long id, @PathVariable String action,
            @RequestBody @Valid ApplicationDtos.InterviewAction data, @AuthenticationPrincipal CustomUserDetails user) {
        var status = switch (action) {
            case "cancel" -> InterviewStatus.ANNULE;
            case "complete" -> InterviewStatus.REALISE;
            default -> InterviewStatus.ABSENT;
        };
        return applications.finishInterview(id, user, data.revision(), status);
    }

    @GetMapping("/{id}/interview/history")
    public List<ApplicationDtos.InterviewHistoryView> interviewHistory(@PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails user) {
        return applications.interviewHistory(id, user);
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public ApplicationDtos.View accept(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return applications.accept(id, user);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public ApplicationDtos.View reject(@PathVariable Long id, @RequestBody @Valid OfferDtos.Motif data,
            @AuthenticationPrincipal CustomUserDetails user) {
        return applications.reject(id, user, data.motif().strip());
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('ETUDIANT')")
    public ApplicationDtos.View withdraw(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return applications.withdraw(id, user);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasRole('ETUDIANT')")
    public ApplicationDtos.View confirm(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return applications.confirm(id, user);
    }

    @GetMapping("/{id}/documents/{kind:cv|lettre}")
    public ResponseEntity<Resource> document(@PathVariable Long id, @PathVariable String kind,
            @AuthenticationPrincipal CustomUserDetails user) {
        var file = applications.download(id, user, kind.equals("cv"));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.name(), StandardCharsets.UTF_8).build().toString())
                .body(file.resource());
    }
}
