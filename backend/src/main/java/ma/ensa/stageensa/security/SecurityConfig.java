package ma.ensa.stageensa.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.List;
import ma.ensa.stageensa.accounts.Role;
import ma.ensa.stageensa.common.ApiErrorResponse;
import ma.ensa.stageensa.common.ClockProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Configuration de sécurité Spring Security 6 :
 * Session HTTP HttpOnly, BCrypt, CSRF compatible SPA React, CORS restrictif et révocation de session (RG5).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        return new HttpSessionCsrfTokenRepository();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    @Profile("dev")
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${stageensa.cors.allowed-origin:http://localhost:5173}") String allowedOrigin) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(allowedOrigin));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN", "X-CSRF-TOKEN"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectMapper objectMapper,
            ClockProvider clockProvider,
            SessionRegistry sessionRegistry,
            SecurityContextRepository securityContextRepository,
            CsrfTokenRepository csrfRepo, JdbcTemplate jdbc) throws Exception {
        http
            .cors(cors -> {})
            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfRepo)
            )
            .securityContext(ctx -> ctx.securityContextRepository(securityContextRepository))
            .addFilterBefore(new OncePerRequestFilter() {
                @Override
                protected boolean shouldNotFilter(HttpServletRequest request) {
                    return !request.getRequestURI().startsWith(request.getContextPath() + "/api/v1/");
                }

                @Override
                protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                        throws ServletException, IOException {
                    var authentication = SecurityContextHolder.getContext().getAuthentication();
                    if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails user) {
                        String validation = jdbc.query("""
                                select case when e.statut_validation='VALIDE' then 'VALIDE' else '-' end from compte c
                                left join etudiant e on e.compte_id=c.id
                                where c.id=? and c.actif=true and c.session_revision=?
                                """, rs -> rs.next() ? rs.getString(1) : null, user.getCompteId(), user.getSessionRevision());
                        if (validation == null) {
                            var session = request.getSession(false);
                            if (session != null) session.invalidate();
                            SecurityContextHolder.clearContext();
                            writeError(response, objectMapper, clockProvider, HttpStatus.UNAUTHORIZED,
                                    "SESSION_EXPIRED", "Session expirée.", request.getRequestURI());
                            return;
                        }
                        if (user.getRole() == Role.ETUDIANT && !validation.equals("VALIDE") && studentBusinessPath(request)) {
                            writeError(response, objectMapper, clockProvider, HttpStatus.FORBIDDEN,
                                    "STUDENT_VALIDATION_REQUIRED", "Votre dossier étudiant doit être validé.", request.getRequestURI());
                            return;
                        }
                    }
                    chain.doFilter(request, response);
                }

                private boolean studentBusinessPath(HttpServletRequest request) {
                    String path = request.getRequestURI().substring(request.getContextPath().length());
                    return path.startsWith("/api/v1/") && !(path.startsWith("/api/v1/auth/")
                            || path.startsWith("/api/v1/profile/") || path.startsWith("/api/v1/notifications")
                            || path.startsWith("/api/v1/referentials/") || path.equals("/api/v1/health"));
                }
            }, CsrfFilter.class)
            .sessionManagement(sm -> sm
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .sessionFixation(sf -> sf.changeSessionId())
                .maximumSessions(-1)
                .sessionRegistry(sessionRegistry)
                .expiredSessionStrategy(event -> writeError(event.getResponse(), objectMapper, clockProvider,
                        HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Session expirée.", event.getRequest().getRequestURI()))
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                .requestMatchers("/actuator/**").denyAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/health", "/api/v1/auth/csrf", "/api/v1/referentials/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/register/student", "/api/v1/auth/register/company").permitAll()
                .requestMatchers("/api/v1/accounts/**", "/api/v1/audit", "/api/v1/parameters/**").hasRole("COORDINATEUR")
                .requestMatchers(HttpMethod.POST, "/api/v1/profile/me/cv").hasRole("ETUDIANT")
                .requestMatchers("/api/v1/**").authenticated()
                .anyRequest().permitAll()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, authEx) -> writeError(
                        res, objectMapper, clockProvider, HttpStatus.UNAUTHORIZED,
                        "UNAUTHORIZED", "Authentification requise.", req.getRequestURI()))
                .accessDeniedHandler((req, res, accessEx) -> writeError(
                        res, objectMapper, clockProvider, HttpStatus.FORBIDDEN,
                        "ACCESS_DENIED", "Accès refusé.", req.getRequestURI()))
            )
            .logout(logout -> logout.logoutUrl("/api/v1/auth/logout")
                    .deleteCookies("JSESSIONID")
                    .logoutSuccessHandler((request, response, auth) -> response.setStatus(204)))
            .requestCache(cache -> cache.disable())
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable());

        return http.build();
    }

    private void writeError(
            HttpServletResponse res,
            ObjectMapper mapper,
            ClockProvider clock,
            HttpStatus status,
            String code,
            String message,
            String path) throws java.io.IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        mapper.writeValue(res.getWriter(), new ApiErrorResponse(
                clock.now(), status.value(), code, message, path, List.of()));
    }
}
