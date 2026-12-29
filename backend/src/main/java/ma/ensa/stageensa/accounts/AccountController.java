package ma.ensa.stageensa.accounts;

import jakarta.validation.Valid;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts")
@PreAuthorize("hasRole('COORDINATEUR')")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public Page<AccountDtos.CompteSummaryDto> accounts(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean actif,
            @RequestParam(required = false) Entreprise.StatutValidation statutValidation,
            @PageableDefault(size = 20) Pageable pageable) {
        return accountService.listManaged(user.getCompteId(), role, actif, statutValidation, pageable);
    }

    @PostMapping("/{compteId}/approve")
    public AccountDtos.CompanyDto approveAccount(@PathVariable Long compteId,
            @AuthenticationPrincipal CustomUserDetails user) {
        return accountService.decideCompanyAccount(compteId, user.getCompteId(), null);
    }

    @PostMapping("/{compteId}/reject")
    public AccountDtos.CompanyDto rejectAccount(@PathVariable Long compteId,
            @Valid @RequestBody AccountDtos.RejectReasonRequest request,
            @AuthenticationPrincipal CustomUserDetails user) {
        return accountService.decideCompanyAccount(compteId, user.getCompteId(), request.motif());
    }

    @GetMapping("/companies")
    public Page<AccountDtos.CompanyDto> listCompanies(
            @RequestParam(name = "statut", required = false) Entreprise.StatutValidation statut,
            @AuthenticationPrincipal CustomUserDetails user,
            @PageableDefault(size = 20) Pageable pageable) {
        return accountService.listCompanies(user.getCompteId(), statut, pageable);
    }

    @GetMapping("/teachers")
    public Page<AccountDtos.TeacherDto> listTeachers(@PageableDefault(size = 20) Pageable pageable) {
        return accountService.listTeachers(pageable);
    }

    @GetMapping("/students")
    public Page<AccountDtos.StudentListItemDto> listStudents(
            @AuthenticationPrincipal CustomUserDetails user,
            @PageableDefault(size = 20) Pageable pageable) {
        return accountService.listStudentsInCoordinatorScope(user.getCompteId(), pageable);
    }

    @PostMapping("/students/{compteId}/approve")
    public ResponseEntity<Void> approveStudent(@PathVariable Long compteId,
            @AuthenticationPrincipal CustomUserDetails user) {
        accountService.decideStudent(compteId, user.getCompteId(), null);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/students/{compteId}/reject")
    public ResponseEntity<Void> rejectStudent(@PathVariable Long compteId,
            @Valid @RequestBody AccountDtos.RejectReasonRequest request,
            @AuthenticationPrincipal CustomUserDetails user) {
        accountService.decideStudent(compteId, user.getCompteId(), request.motif().strip());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/teachers")
    public ResponseEntity<AccountDtos.TeacherDto> createTeacher(
            @Valid @RequestBody AccountDtos.CreateTeacherRequest req,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(accountService.createTeacher(req, user.getCompteId()));
    }

    @PostMapping("/companies/{entrepriseId}/approve")
    public AccountDtos.CompanyDto approveCompany(
            @PathVariable Long entrepriseId,
            @AuthenticationPrincipal CustomUserDetails user) {
        return accountService.approveCompany(entrepriseId, user.getCompteId());
    }

    @PostMapping("/companies/{entrepriseId}/reject")
    public AccountDtos.CompanyDto rejectCompany(
            @PathVariable Long entrepriseId,
            @Valid @RequestBody AccountDtos.RejectReasonRequest req,
            @AuthenticationPrincipal CustomUserDetails user) {
        return accountService.rejectCompany(entrepriseId, req.motif(), user.getCompteId());
    }

    @PostMapping("/{compteId}/activate")
    public AccountDtos.CompteSummaryDto activate(
            @PathVariable Long compteId,
            @AuthenticationPrincipal CustomUserDetails user) {
        return accountService.activateAccount(compteId, user.getCompteId());
    }

    @PostMapping("/{compteId}/deactivate")
    public AccountDtos.CompteSummaryDto deactivate(
            @PathVariable Long compteId,
            @AuthenticationPrincipal CustomUserDetails user) {
        return accountService.deactivateAccount(compteId, user.getCompteId());
    }
}
