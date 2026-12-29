package ma.ensa.stageensa.conventions;

import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class ConventionController {
    private final ConventionService conventions;
    private final AvenantService amendments;
    private final ConventionApprovalService approvals;

    public ConventionController(ConventionService conventions, AvenantService amendments, ConventionApprovalService approvals) {
        this.conventions = conventions;
        this.amendments = amendments;
        this.approvals = approvals;
    }

    @GetMapping("/conventions")
    public Page<ConventionDtos.View> list(@AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) ConventionStatus statut, Pageable page) {
        return conventions.list(user, statut, page);
    }

    @GetMapping("/conventions/{id}")
    public ConventionDtos.View detail(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return conventions.detail(id, user);
    }

    @PutMapping("/conventions/{id}")
    public ConventionDtos.View update(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody ConventionDtos.Edit data) {
        return conventions.update(id, user, data);
    }

    @PostMapping("/conventions/{id}/submit")
    public ConventionDtos.View submit(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return conventions.submit(id, user);
    }

    @PostMapping("/conventions/{id}/approve")
    public ConventionDtos.View approve(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return conventions.approve(id, user);
    }

    @PostMapping("/conventions/{id}/reject")
    public ConventionDtos.View reject(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody ConventionDtos.Reason data) {
        return conventions.reject(id, user, data.motif().strip());
    }

    @PostMapping("/conventions/{id}/correct")
    public ConventionDtos.View correct(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return conventions.correct(id, user);
    }

    @PostMapping("/conventions/{id}/cancel")
    public ConventionDtos.View cancel(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody ConventionDtos.Reason data) {
        return conventions.cancel(id, user, data.motif().strip());
    }

    @GetMapping("/conventions/{id}/{variant:pdf|signed-document}")
    public ResponseEntity<Resource> document(@PathVariable Long id, @PathVariable String variant,
            @AuthenticationPrincipal CustomUserDetails user) {
        var pdf = conventions.document(id, user, variant.equals("signed-document"));
        return attachment(pdf.content(), pdf.filename());
    }

    @PostMapping(value = "/conventions/{id}/signed-document", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ConventionDtos.View upload(@PathVariable Long id, @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails user) {
        return conventions.uploadSigned(id, user, file);
    }

    @PostMapping("/conventions/{id}/sign")
    public ConventionDtos.View sign(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return conventions.sign(id, user);
    }

    @GetMapping("/conventions/{id}/approvals")
    public List<ConventionApprovalService.Version> approvals(@PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails user) {
        return approvals.list(id, user);
    }

    @PostMapping("/conventions/{id}/approvals")
    public ConventionApprovalService.Version approveVersion(@PathVariable Long id,
            @Valid @RequestBody ConventionApprovalService.Input data, @AuthenticationPrincipal CustomUserDetails user) {
        return approvals.approve(id, user, data);
    }

    @PostMapping("/conventions/{id}/approval-versions")
    @ResponseStatus(HttpStatus.CREATED)
    public ConventionApprovalService.Version revise(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return approvals.revise(id, user);
    }

    @GetMapping("/conventions/{id}/approval-versions/{version}/{variant:pdf|final-pdf}")
    public ResponseEntity<Resource> approvalPdf(@PathVariable Long id, @PathVariable int version,
            @PathVariable String variant, @AuthenticationPrincipal CustomUserDetails user) {
        var document = approvals.download(id, version, variant.equals("final-pdf"), user);
        return attachment(document.content(), document.filename());
    }

    @GetMapping("/tutors")
    public List<ConventionDtos.Tutor> tutors(@AuthenticationPrincipal CustomUserDetails user) {
        return conventions.tutors(user);
    }

    @PostMapping("/tutors") @ResponseStatus(HttpStatus.CREATED)
    public ConventionDtos.Tutor addTutor(@AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody ConventionDtos.TutorInput data) {
        return conventions.createTutor(user, data);
    }

    @GetMapping("/internships/{id}/supervisors")
    public List<ConventionDtos.Supervisor> teachers(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return conventions.supervisors(id, user);
    }

    @PostMapping("/internships/{id}/supervisor")
    public ConventionDtos.View assign(@PathVariable Long id, @Valid @RequestBody ConventionDtos.SupervisorInput data,
            @AuthenticationPrincipal CustomUserDetails user) {
        return conventions.assign(id, data.enseignantId(), user);
    }

    @GetMapping("/conventions/{id}/amendments")
    public List<AvenantService.View> amendments(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return amendments.list(id, user);
    }

    @PostMapping("/conventions/{id}/amendments") @ResponseStatus(HttpStatus.CREATED)
    public AvenantService.View addAmendment(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody AvenantService.Input data) {
        return amendments.create(id, user, data);
    }

    @PostMapping("/conventions/{id}/amendments/{amendment}/submit")
    public AvenantService.View submitAmendment(@PathVariable Long id, @PathVariable Long amendment,
            @AuthenticationPrincipal CustomUserDetails user) {
        return amendments.submit(id, amendment, user);
    }

    @PostMapping("/conventions/{id}/amendments/{amendment}/approve")
    public AvenantService.View approveAmendment(@PathVariable Long id, @PathVariable Long amendment,
            @AuthenticationPrincipal CustomUserDetails user) {
        return amendments.decide(id, amendment, user, null);
    }

    @PostMapping("/conventions/{id}/amendments/{amendment}/reject")
    public AvenantService.View rejectAmendment(@PathVariable Long id, @PathVariable Long amendment,
            @AuthenticationPrincipal CustomUserDetails user, @Valid @RequestBody ConventionDtos.Reason data) {
        return amendments.decide(id, amendment, user, data.motif().strip());
    }

    public static ResponseEntity<Resource> attachment(Resource content, String name) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(name, StandardCharsets.UTF_8).build().toString()).body(content);
    }
}
