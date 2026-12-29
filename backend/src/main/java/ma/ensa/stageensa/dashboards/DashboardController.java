package ma.ensa.stageensa.dashboards;

import jakarta.validation.Valid;
import java.util.Map;
import ma.ensa.stageensa.conventions.ConventionDtos;
import ma.ensa.stageensa.offers.InternshipType;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) { this.service = service; }

    @GetMapping("/dashboard/student")
    public DashboardService.Student student(@AuthenticationPrincipal CustomUserDetails user) { return service.student(user); }

    @GetMapping("/dashboard/company")
    public DashboardService.Company company(@AuthenticationPrincipal CustomUserDetails user) { return service.company(user); }

    @GetMapping("/dashboard/teacher")
    public DashboardService.Teacher teacher(@AuthenticationPrincipal CustomUserDetails user) { return service.teacher(user); }

    @GetMapping("/dashboard/coordinator")
    public DashboardService.Coordinator coordinator(@RequestParam Long anneeId,
            @RequestParam(required = false) InternshipType typeStage, @AuthenticationPrincipal CustomUserDetails user) {
        return service.coordinator(user, anneeId, typeStage);
    }

    @GetMapping("/exports/{type}")
    public ResponseEntity<byte[]> export(@PathVariable String type,@RequestParam Long anneeId,
            @AuthenticationPrincipal CustomUserDetails user) {
        var bytes = service.export(user,anneeId,type);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(type + ".csv").build().toString())
                .body(bytes);
    }

    @PostMapping("/academic-years/{id}/close")
    public Map<String, Boolean> close(@PathVariable Long id, @Valid @RequestBody ConventionDtos.Reason reason,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.close(id,user,reason.motif().strip());
    }
}
