package ma.ensa.stageensa.accounts;

import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {
    public record RecruitmentRequest(@jakarta.validation.constraints.NotNull
            @jakarta.validation.constraints.Positive Long filiereId) {}
    private final ProfileService profiles;
    private final AccountService accounts;

    public ProfileController(ProfileService profiles, AccountService accounts) {
        this.profiles = profiles;
        this.accounts = accounts;
    }

    @PostMapping("/me/validation/resubmit")
    @PreAuthorize("hasRole('ETUDIANT')")
    public AccountDtos.MeResponseDto resubmit(@AuthenticationPrincipal CustomUserDetails user) {
        accounts.resubmitStudent(user.getCompteId());
        return profiles.getMyProfile(user.getCompteId());
    }

    @GetMapping("/me/recruitment")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public java.util.List<RecruitmentAuthorizations.Track> recruitment(@AuthenticationPrincipal CustomUserDetails user) {
        return accounts.companyRecruitment(user.getCompteId());
    }

    @PostMapping("/me/recruitment")
    @PreAuthorize("hasRole('ENTREPRISE')")
    public java.util.List<RecruitmentAuthorizations.Track> requestRecruitment(@AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody RecruitmentRequest request) {
        return accounts.requestRecruitment(user.getCompteId(), request.filiereId());
    }

    @PutMapping("/me")
    public AccountDtos.MeResponseDto update(@AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody AccountDtos.UpdateProfileRequest request) {
        return profiles.updateMyProfile(user.getCompteId(), request);
    }

    @PostMapping(value = "/me/cv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ETUDIANT')")
    public AccountDtos.MeResponseDto upload(@AuthenticationPrincipal CustomUserDetails user,
            @RequestParam("file") MultipartFile file) {
        return profiles.uploadMyCv(user.getCompteId(), file);
    }

    @GetMapping("/students/{id}/cv")
    @PreAuthorize("hasAnyRole('ETUDIANT','COORDINATEUR')")
    public ResponseEntity<Resource> download(@AuthenticationPrincipal CustomUserDetails user, @PathVariable Long id) {
        var file = profiles.loadStudentCv(id, user.getCompteId(), user.getRole());
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.filename(), StandardCharsets.UTF_8).build().toString())
                .body(file.resource());
    }
}
