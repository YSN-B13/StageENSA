package ma.ensa.stageensa.accounts;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.Locale;
import java.nio.charset.StandardCharsets;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AccountService accountService;
    private final ProfileService profileService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SessionRegistry sessionRegistry;
    private final CsrfTokenRepository csrfTokenRepository;

    public AuthController(
            AccountService accountService,
            ProfileService profileService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository,
            SessionRegistry sessionRegistry,
            CsrfTokenRepository csrfTokenRepository) {
        this.accountService = accountService;
        this.profileService = profileService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.sessionRegistry = sessionRegistry;
        this.csrfTokenRepository = csrfTokenRepository;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of(
                "headerName", token.getHeaderName(),
                "parameterName", token.getParameterName(),
                "token", token.getToken()
        );
    }

    @PostMapping("/register/student")
    public ResponseEntity<AccountDtos.CompteSummaryDto> registerStudent(
            @Valid @RequestBody AccountDtos.StudentRegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.registerStudent(req));
    }

    @PostMapping("/register/company")
    public ResponseEntity<AccountDtos.CompanyDto> registerCompany(
            @Valid @RequestBody AccountDtos.CompanyRegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.registerCompany(req));
    }

    @PostMapping("/login")
    public AccountDtos.MeResponseDto login(
            @Valid @RequestBody AccountDtos.LoginRequest req,
            HttpServletRequest request,
            HttpServletResponse response) {
        if (req.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Identifiants invalides.");
        }
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(Locale.ROOT), req.password()));
        CustomUserDetails details = (CustomUserDetails) auth.getPrincipal();
        var profile = profileService.getMyProfile(details.getCompteId());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);

        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            sessionRegistry.removeSessionInformation(oldSession.getId());
            request.changeSessionId();
        } else {
            request.getSession(true);
        }
        csrfTokenRepository.saveToken(null, request, response);
        securityContextRepository.saveContext(context, request, response);
        HttpSession session = request.getSession(false);
        if (session != null) {
            sessionRegistry.registerNewSession(session.getId(), auth.getPrincipal());
        }

        return profile;
    }

    @GetMapping("/me")
    public AccountDtos.MeResponseDto me(@AuthenticationPrincipal CustomUserDetails user) {
        return profileService.getMyProfile(user.getCompteId());
    }
}
