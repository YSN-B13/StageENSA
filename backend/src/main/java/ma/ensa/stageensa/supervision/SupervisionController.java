package ma.ensa.stageensa.supervision;

import jakarta.validation.Valid;
import java.util.List;
import ma.ensa.stageensa.conventions.ConventionController;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class SupervisionController {
    private final SupervisionService service;

    public SupervisionController(SupervisionService service) { this.service = service; }

    @GetMapping("/internships/{id}")
    public SupervisionDtos.Followup followup(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return service.followup(id, user);
    }

    @GetMapping("/internships/{id}/reports")
    public List<SupervisionDtos.Report> reports(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return service.followup(id, user).rapports();
    }

    @PostMapping(value = "/internships/{id}/reports", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SupervisionDtos.Report upload(@PathVariable Long id, @Valid @ModelAttribute SupervisionDtos.ReportInput data,
            @RequestParam("file") MultipartFile file, @AuthenticationPrincipal CustomUserDetails user) {
        return service.upload(id, user, data, file);
    }

    @GetMapping("/reports/{id}/pdf")
    public ResponseEntity<Resource> report(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        var doc = service.download(id, user);
        return ConventionController.attachment(doc.content(), doc.filename());
    }

    @PostMapping("/reports/{id}/comments") @ResponseStatus(HttpStatus.CREATED)
    public SupervisionDtos.Report comment(@PathVariable Long id, @Valid @RequestBody SupervisionDtos.CommentInput data,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.comment(id, user, data.contenu().strip());
    }

    @GetMapping("/internships/{id}/evaluation/criteria")
    public List<SupervisionDtos.Criteria> criteria(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return service.criteria(id, user);
    }

    @PostMapping("/internships/{id}/evaluation") @ResponseStatus(HttpStatus.CREATED)
    public SupervisionDtos.Evaluation evaluate(@PathVariable Long id, @Valid @RequestBody SupervisionDtos.EvaluationInput data,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.evaluate(id, user, data);
    }

    @GetMapping("/evaluation-criteria")
    public List<SupervisionDtos.Criteria> criteriaAdmin(@AuthenticationPrincipal CustomUserDetails user) {
        return service.criteriaForCoordinator(user);
    }

    @PostMapping("/evaluation-criteria") @ResponseStatus(HttpStatus.CREATED)
    public SupervisionDtos.Criteria createCriterion(@Valid @RequestBody SupervisionDtos.CriterionInput data,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.administer(null, user, data);
    }

    @PutMapping("/evaluation-criteria/{id}")
    public SupervisionDtos.Criteria updateCriterion(@PathVariable Long id, @Valid @RequestBody SupervisionDtos.CriterionInput data,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.administer(id, user, data);
    }
}
