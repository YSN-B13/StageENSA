package ma.ensa.stageensa.defenses;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import ma.ensa.stageensa.conventions.ConventionController;
import ma.ensa.stageensa.conventions.ConventionDtos;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class DefenseController {
    private final DefenseService service;

    public DefenseController(DefenseService service) { this.service = service; }

    @GetMapping("/internships/{id}/final-report")
    public DefenseDtos.Report report(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return service.report(id, user);
    }

    @PostMapping(value="/internships/{id}/final-report", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DefenseDtos.Report upload(@PathVariable Long id, @RequestParam MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.upload(id, user, file);
    }

    @GetMapping("/internships/{id}/final-report/pdf")
    public ResponseEntity<Resource> downloadReport(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        var file = service.downloadReport(id, user);
        return ConventionController.attachment(file.content(), file.filename());
    }

    @PostMapping("/defenses") @ResponseStatus(HttpStatus.CREATED)
    public DefenseDtos.View schedule(@Valid @RequestBody DefenseDtos.Schedule input, @AuthenticationPrincipal CustomUserDetails user) {
        return service.schedule(input, user);
    }

    @GetMapping("/defenses")
    public DefenseDtos.ListView list(@RequestParam(defaultValue="0") @Min(0) int page,
            @RequestParam(defaultValue="20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.list(user, page, size);
    }

    @GetMapping("/defenses/{id}")
    public DefenseDtos.View detail(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return service.detail(id, user);
    }

    @PostMapping("/defenses/{id}/grades")
    public DefenseDtos.View grade(@PathVariable Long id, @Valid @RequestBody DefenseDtos.Note note,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.grade(id, user, note.note());
    }

    @PostMapping("/defenses/{id}/validate-pv")
    public DefenseDtos.View validate(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return service.validate(id, user);
    }

    @GetMapping("/defenses/{id}/pv/{version}")
    public ResponseEntity<Resource> pv(@PathVariable Long id, @PathVariable int version,
            @AuthenticationPrincipal CustomUserDetails user) {
        var pdf = service.downloadPv(id, version, user);
        return ConventionController.attachment(pdf.content(), pdf.filename());
    }

    @PostMapping("/defenses/{id}/grade-correction-requests")
    public DefenseDtos.View request(@PathVariable Long id, @Valid @RequestBody DefenseDtos.CorrectionInput data,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.requestCorrection(id, user, data);
    }

    @PostMapping("/defenses/{id}/grade-correction-requests/{request}/approve")
    public DefenseDtos.View approve(@PathVariable Long id,@PathVariable Long request,
            @AuthenticationPrincipal CustomUserDetails user) {
        return service.decideCorrection(id, request, user, null);
    }

    @PostMapping("/defenses/{id}/grade-correction-requests/{request}/reject")
    public DefenseDtos.View reject(@PathVariable Long id,@PathVariable Long request,
            @Valid @RequestBody ConventionDtos.Reason data, @AuthenticationPrincipal CustomUserDetails user) {
        return service.decideCorrection(id, request, user, data.motif().strip());
    }

    @GetMapping("/rooms")
    public List<DefenseDtos.Room> rooms(@AuthenticationPrincipal CustomUserDetails user) { return service.rooms(user); }

    @PostMapping("/rooms") @ResponseStatus(HttpStatus.CREATED)
    public List<DefenseDtos.Room> createRoom(@Valid @RequestBody DefenseDtos.RoomInput data,
            @AuthenticationPrincipal CustomUserDetails user) { return service.saveRoom(null, data, user); }

    @PutMapping("/rooms/{id}")
    public List<DefenseDtos.Room> updateRoom(@PathVariable Long id, @Valid @RequestBody DefenseDtos.RoomInput data,
            @AuthenticationPrincipal CustomUserDetails user) { return service.saveRoom(id, data, user); }
}
