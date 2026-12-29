package ma.ensa.stageensa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import ma.ensa.stageensa.accounts.*;
import ma.ensa.stageensa.common.ClockProvider;
import ma.ensa.stageensa.referentials.*;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ActiveProfilesResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles(resolver = AccountsIntegrationTest.ProfileSelector.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AccountsIntegrationTest {
    private static final String API = "/api/v1";
    private static final String PASSWORD = "Essai-local-2026";

    @Autowired private WebApplicationContext context;
    @Autowired private ObjectMapper json;
    @Autowired private FiliereRepository filieres;
    @Autowired private AnneeUniversitaireRepository years;
    @Autowired private CompteRepository accounts;
    @Autowired private CoordinateurRepository coordinators;
    @Autowired private PasswordEncoder passwords;
    @Autowired private PlatformTransactionManager transactions;
    @Autowired private ClockProvider clock;
    @Autowired private JdbcTemplate jdbc;
    private MockMvc mvc;
    private Filiere filiere;
    private Filiere otherFiliere;
    private AnneeUniversitaire year;

    @BeforeEach
    void prepare() {
        mvc = webAppContextSetup(context).apply(springSecurity()).build();
        filiere = filieres.save(new Filiere("A" + token(), "Filière de test A"));
        otherFiliere = filieres.save(new Filiere("B" + token(), "Filière de test B"));
        year = years.save(new AnneeUniversitaire(token(), LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 7, 31), true));
    }

    @Test
    void unknownRoutesAndUnsupportedMethodsReturnClientErrors() throws Exception {
        var unknown = mvc.perform(get(API + "/referentials/absente")).andReturn().getResponse();
        assertEquals(404, unknown.getStatus());
        assertEquals("ROUTE_NOT_FOUND", json.readTree(unknown.getContentAsString()).path("code").asText());

        var wrongMethod = mvc.perform(post(API + "/referentials/filieres").with(user("recette")).with(csrf()))
                .andReturn().getResponse();
        assertEquals(405, wrongMethod.getStatus());
        assertTrue(wrongMethod.getHeader("Allow").contains("GET"));
    }

    @Test
    @Order(1)
    void firstCoordinatorBootstrapDoesNotOverwriteAnExistingCoordinator() {
        String email = token() + "@example.test";
        boolean alreadyInitialized = accounts.existsByRole(Role.COORDINATEUR);
        var settings = new MockEnvironment()
                .withProperty("stageensa.bootstrap.email", email)
                .withProperty("stageensa.bootstrap.password", PASSWORD)
                .withProperty("stageensa.bootstrap.nom", "Initial")
                .withProperty("stageensa.bootstrap.prenom", "Coordination")
                .withProperty("stageensa.bootstrap.filiere", filiere.getCode());
        var bootstrap = new CoordinatorBootstrap(accounts, coordinators, filieres, passwords, clock, settings);
        var transaction = new TransactionTemplate(transactions);
        transaction.executeWithoutResult(status -> bootstrap.run(new DefaultApplicationArguments()));
        if (alreadyInitialized) {
            assertTrue(accounts.findByEmailIgnoreCase(email).isEmpty());
            return;
        }
        var original = accounts.findByEmailIgnoreCase(email).orElseThrow();
        assertEquals(Role.COORDINATEUR, original.getRole());
        assertTrue(passwords.matches(PASSWORD, original.getPasswordHash()));
        assertTrue(coordinators.findByCompteId(original.getId()).isPresent());
        transaction.executeWithoutResult(status -> bootstrap.run(new DefaultApplicationArguments()));
        assertEquals(original.getId(), accounts.findByEmailIgnoreCase(email).orElseThrow().getId());
    }

    @Test
    void accountWriteRollsBackWhenTransactionFails() {
        String email = token() + "@example.test";
        String passwordHash = passwords.encode(PASSWORD);
        var transaction = new TransactionTemplate(transactions);
        assertThrows(IllegalStateException.class, () -> transaction.executeWithoutResult(status -> {
            var account = new Compte(email, passwordHash, Role.ETUDIANT, "Rollback", "Test", null, Instant.now());
            accounts.saveAndFlush(account);
            assertTrue(accounts.findByEmailIgnoreCase(email).isPresent());
            throw new IllegalStateException("Incident de recette");
        }));
        assertTrue(accounts.findByEmailIgnoreCase(email).isEmpty());
    }

    @Test
    void registrationValidatesUniquenessRoleAndArchive() throws Exception {
        String email = token() + "@example.test";
        var fields = student(filiere, email);
        var anonymous = new MockHttpSession();
        assertEquals(403, mvc.perform(post(API + "/auth/register/student")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(fields)))
                .andReturn().getResponse().getStatus());
        assertEquals(201, send(post(API + "/auth/register/student"), anonymous, fields).getResponse().getStatus());
        var account = accounts.findByEmailIgnoreCase(email).orElseThrow();
        assertEquals(Role.ETUDIANT, account.getRole());
        assertFalse(PASSWORD.equals(account.getPasswordHash()));
        assertTrue(passwords.matches(PASSWORD, account.getPasswordHash()));
        assertEquals(409, send(post(API + "/auth/register/student"), anonymous, fields).getResponse().getStatus());
        fields.put("email", token() + "@example.test");
        assertEquals(409, send(post(API + "/auth/register/student"), anonymous, fields).getResponse().getStatus());
        fields.put("role", "COORDINATEUR");
        assertEquals(400, send(post(API + "/auth/register/student"), anonymous, fields).getResponse().getStatus());
        fields.remove("role");
        fields.put("numeroEtudiant", token());
        fields.put("anneeEtude", 6);
        assertEquals(400, send(post(API + "/auth/register/student"), anonymous, fields).getResponse().getStatus());
        fields.put("anneeEtude", 3);
        year.setCloturee(true);
        years.save(year);
        assertEquals(409, send(post(API + "/auth/register/student"), anonymous, fields).getResponse().getStatus());
        assertTrue(accounts.findByEmailIgnoreCase((String) fields.get("email")).isEmpty());
    }

    @Test
    void studentValidationRequiresTheOwnCoordinatorAndAllowsResubmission() throws Exception {
        var student = register(filiere);
        var session = login(student.path("email").asText());
        var coordinator = coordinator();
        var outside = coordinator(otherFiliere);
        var path = API + "/accounts/students/" + student.path("id").asLong();
        assertEquals(403, mvc.perform(get(API + "/dashboard/student").session(session)).andReturn().getResponse().getStatus());
        assertEquals(403, send(post(path + "/approve"), outside, null).getResponse().getStatus());
        assertEquals(204, send(post(path + "/reject"), coordinator,
                Map.of("motif", "Compléter le dossier")).getResponse().getStatus());
        assertEquals(409, send(post(path + "/approve"), coordinator, null).getResponse().getStatus());
        var resubmission = send(post(API + "/profile/me/validation/resubmit"), session, null);
        assertEquals(200, resubmission.getResponse().getStatus());
        assertEquals("EN_ATTENTE", json(resubmission).path("etudiant").path("statutDossier").asText());
        assertEquals(204, send(post(path + "/approve"), coordinator, null).getResponse().getStatus());
        assertEquals(200, mvc.perform(get(API + "/dashboard/student").session(session)).andReturn().getResponse().getStatus());
    }

    @Test
    void sessionsAndStudentScopeAreEnforced() throws Exception {
        assertEquals(401, mvc.perform(get(API + "/auth/me")).andReturn().getResponse().getStatus());
        var student = register(filiere);
        var other = register(otherFiliere);
        var session = login(student.path("email").asText());
        var outsider = login(other.path("email").asText());
        var ownProfile = json(mvc.perform(get(API + "/auth/me").session(session)).andReturn());
        long studentId = ownProfile.path("etudiant").path("etudiantId").asLong();
        assertEquals(403, mvc.perform(get(API + "/profile/students/" + studentId + "/cv")
                .session(outsider)).andReturn().getResponse().getStatus());
        var invalid = multipart(API + "/profile/me/cv").file(new MockMultipartFile(
                "file", "cv.pdf", "application/pdf", "%PDF-1.7\nceci n’est pas un PDF".getBytes()));
        assertEquals(400, send(invalid, session, null).getResponse().getStatus());
        try (var pdf = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            pdf.addPage(new PDPage());
            pdf.save(bytes);
            var valid = multipart(API + "/profile/me/cv").file(new MockMultipartFile(
                    "file", "cv.pdf", "application/pdf", bytes.toByteArray()));
            assertEquals(200, send(valid, session, null).getResponse().getStatus());
        }
        var download = mvc.perform(get(API + "/profile/students/" + studentId + "/cv").session(session)).andReturn();
        assertEquals(200, download.getResponse().getStatus());
        assertTrue(download.getResponse().getHeader("Content-Disposition").startsWith("attachment"));
        assertEquals(403, send(post(API + "/accounts/teachers"), session, Map.of()).getResponse().getStatus());
        var coordinator = coordinator();
        assertEquals(403, send(post(API + "/accounts/" + other.path("id").asLong() + "/deactivate"),
                coordinator, null).getResponse().getStatus());
        assertEquals(200, send(post(API + "/accounts/" + student.path("id").asLong() + "/deactivate"),
                coordinator, null).getResponse().getStatus());
        assertEquals(401, mvc.perform(get(API + "/auth/me").session(session)).andReturn().getResponse().getStatus());
        assertEquals(401, send(post(API + "/auth/login"), new MockHttpSession(),
                Map.of("email", student.path("email").asText(), "password", PASSWORD)).getResponse().getStatus());
        assertEquals(204, send(post(API + "/auth/logout"), outsider, null).getResponse().getStatus());
        assertTrue(outsider.isInvalid());
    }

    @Test
    void persistedRevisionRejectsSessionAbsentFromLocalRegistryAfterReactivation() throws Exception {
        var student = register(filiere);
        var original = login(student.path("email").asText());
        var remote = new MockHttpSession();
        remote.setAttribute("SPRING_SECURITY_CONTEXT", original.getAttribute("SPRING_SECURITY_CONTEXT"));
        assertEquals(200, mvc.perform(get(API + "/auth/me").session(remote)).andReturn().getResponse().getStatus());
        var coordinator = coordinator();
        String account = API + "/accounts/" + student.path("id").asLong();
        assertEquals(200, send(post(account + "/deactivate"), coordinator, null).getResponse().getStatus());
        assertEquals(200, send(post(account + "/activate"), coordinator, null).getResponse().getStatus());
        assertEquals(401, mvc.perform(get(API + "/auth/me").session(remote)).andReturn().getResponse().getStatus());
        assertTrue(remote.isInvalid());
        login(student.path("email").asText());
    }

    @Test
    void coordinatorCreatesTeacherAndTeacherUpdatesOwnProfile() throws Exception {
        var coordinator = coordinator();
        String email = token() + "@example.test";
        var created = send(post(API + "/accounts/teachers"), coordinator,
                Map.of("email", email, "password", PASSWORD, "nom", "Enseignant", "prenom", "Test",
                        "departement", "Informatique", "specialite", "Bases de données"));
        assertEquals(201, created.getResponse().getStatus(), created.getResponse().getContentAsString());
        assertEquals(Role.ENSEIGNANT, accounts.findByEmailIgnoreCase(email).orElseThrow().getRole());
        var teacher = login(email);
        var updated = send(put(API + "/profile/me"), teacher,
                Map.of("nom", "Enseignant", "prenom", "Test", "departement", "Données", "specialite", "SQL"));
        assertEquals(200, updated.getResponse().getStatus());
        assertEquals("Données", json(updated).path("enseignant").path("departement").asText());
        assertEquals(403, mvc.perform(get(API + "/accounts/students").session(teacher)).andReturn().getResponse().getStatus());
    }

    @Test
    void companyDecisionIsVisibleInProfileNotificationsAndAudit() throws Exception {
        String email = token() + "@example.test";
        var registration = send(post(API + "/auth/register/company"), new MockHttpSession(),
                Map.of("email", email, "password", PASSWORD, "nom", "Contact", "prenom", "Test",
                       "raisonSociale", "Atelier fictif", "secteur", "Industrie", "ville", "Khouribga",
                       "responsableNom", "Contact Test", "filiereIds", java.util.List.of(filiere.getId())));
        assertEquals(201, registration.getResponse().getStatus());
        var company = json(registration);
        assertEquals("EN_ATTENTE", company.path("statutValidation").asText());
        var session = login(email);
        var coordinator = coordinator();
        var companyPath = API + "/accounts/companies/" + company.path("entrepriseId").asLong();
        assertEquals(400, send(post(companyPath + "/reject"), coordinator, Map.of("motif", " "))
                .getResponse().getStatus());
        assertEquals(200, send(post(companyPath + "/reject"), coordinator, Map.of("motif", "Dossier incomplet"))
                .getResponse().getStatus());
        assertEquals(409, send(post(companyPath + "/approve"), coordinator, null).getResponse().getStatus());
        var profile = json(mvc.perform(get(API + "/auth/me").session(session)).andReturn());
        assertEquals("REFUSEE", profile.path("entreprise").path("statutValidation").asText());
        assertEquals("Dossier incomplet", profile.path("entreprise").path("motifRefus").asText());
        var notices = json(mvc.perform(get(API + "/notifications").session(session)).andReturn()).path("content");
        assertEquals(1, notices.size());
        assertEquals(200, send(post(API + "/notifications/" + notices.get(0).path("id").asLong() + "/read"),
                session, null).getResponse().getStatus());
        long companyId = company.path("entrepriseId").asLong();
        long authorizationId = jdbc.queryForObject("select id from entreprise_filiere where entreprise_id=?", Long.class, companyId);
        var audit = json(mvc.perform(get(API + "/audit")
                .param("entiteType", "ENTREPRISE_FILIERE")
                .param("decision", "ENTREPRISE_REFUSEE")
                .param("size", "100")
                .session(coordinator)).andReturn()).path("content");
        assertTrue(java.util.stream.StreamSupport.stream(audit.spliterator(), false)
                .anyMatch(entry -> entry.path("entiteId").asLong() == authorizationId
                && entry.path("decision").asText().equals("ENTREPRISE_REFUSEE")
                && entry.path("motif").asText().equals("Dossier incomplet")));
    }

    @Test
    @EnabledIfSystemProperty(named = "stageensa.mysql.integration", matches = "true")
    void conflictingCompanyAccountDecisionsKeepOneAuditAndNotification() throws Exception {
        String email = token() + "@example.test";
        var registration = send(post(API + "/auth/register/company"), new MockHttpSession(),
                Map.of("email", email, "password", PASSWORD, "nom", "El Amrani", "prenom", "Mouna",
                       "raisonSociale", "Atlas Dossier", "secteur", "Industrie", "ville", "Rabat",
                       "responsableNom", "Mouna El Amrani", "filiereIds", java.util.List.of(filiere.getId())));
        assertEquals(201, registration.getResponse().getStatus());
        var dto = json(registration);
        long companyId = dto.path("entrepriseId").asLong();
        long accountId = dto.path("compteId").asLong();
        var approveSession = coordinator();
        var rejectSession = coordinator();
        String path = API + "/accounts/" + accountId;
        try (var workers = Executors.newVirtualThreadPerTaskExecutor();
                var connection = jdbc.getDataSource().getConnection();
                var statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            long blockingConnection;
            try (var result = statement.executeQuery("select connection_id()")) {
                assertTrue(result.next());
                blockingConnection = result.getLong(1);
            }
            try (var lock = connection.prepareStatement("select id from entreprise where id=? for update")) {
                lock.setLong(1, companyId);
                try (var result = lock.executeQuery()) {
                    assertTrue(result.next());
                }
            }
            var approve = workers.submit(() -> send(post(path + "/approve"), approveSession, null).getResponse().getStatus());
            var reject = workers.submit(() -> send(post(path + "/reject"), rejectSession,
                    Map.of("motif", "Dossier incomplet")).getResponse().getStatus());
            try {
                int waiting = 0;
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
                while (waiting < 2 && System.nanoTime() < deadline) {
                    waiting = jdbc.queryForObject("""
                            select count(distinct w.requesting_thread_id)
                            from performance_schema.data_lock_waits w
                            join performance_schema.threads t on t.thread_id=w.blocking_thread_id
                            join performance_schema.data_locks l on l.engine_lock_id=w.requesting_engine_lock_id
                            where t.processlist_id=? and l.object_schema=database() and l.object_name='entreprise'
                            """, Integer.class, blockingConnection);
                    if (waiting < 2) Thread.sleep(25);
                }
                assertEquals(2, waiting, "Les deux décisions doivent être en attente sur la même entreprise");
            } finally {
                connection.rollback();
            }
            int approved = approve.get(10, TimeUnit.SECONDS);
            int rejected = reject.get(10, TimeUnit.SECONDS);
            assertEquals(200, Math.min(approved, rejected));
            assertEquals(409, Math.max(approved, rejected));
            assertEquals(approved == 200 ? "VALIDEE" : "REFUSEE",
                    jdbc.queryForObject("select statut_validation from entreprise where id=?", String.class, companyId));
            assertEquals(1, jdbc.queryForObject("""
                    select count(*) from historique_validation h join entreprise_filiere f on f.id=h.entite_id
                    where h.entite_type='ENTREPRISE_FILIERE' and f.entreprise_id=? and h.decision<>'ENTREPRISE_DEMANDE'
                    """, Integer.class, companyId));
            assertEquals(1, jdbc.queryForObject(
                    "select count(*) from notification where destinataire_compte_id=?", Integer.class, accountId));
            assertEquals(1, jdbc.queryForObject(
                    "select count(*) from notification_outbox where destinataire_email=?", Integer.class, email));
        }
    }

    private JsonNode register(Filiere f) throws Exception {
        var result = send(post(API + "/auth/register/student"), new MockHttpSession(),
                student(f, token() + "@example.test"));
        assertEquals(201, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        return json(result);
    }

    private Map<String, Object> student(Filiere f, String email) {
        return new HashMap<>(Map.of("email", email, "password", PASSWORD, "nom", "Étudiant", "prenom", "Test",
                "numeroEtudiant", token(), "filiereId", f.getId(), "anneeEtude", 3, "anneeUniversitaireId", year.getId()));
    }

    private MockHttpSession coordinator() throws Exception {
        return coordinator(filiere);
    }

    private MockHttpSession coordinator(Filiere track) throws Exception {
        String email = token() + "@example.test";
        var account = accounts.save(new Compte(email, passwords.encode(PASSWORD), Role.COORDINATEUR,
                "Coordination", "Test", null, Instant.now()));
        coordinators.save(new Coordinateur(account, track));
        return login(email);
    }

    private MockHttpSession login(String email) throws Exception {
        var session = new MockHttpSession();
        String originalId = session.getId();
        var result = send(post(API + "/auth/login"), session, Map.of("email", email, "password", PASSWORD));
        assertEquals(200, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        assertFalse(originalId.equals(session.getId()));
        return session;
    }

    private MvcResult send(MockHttpServletRequestBuilder request, MockHttpSession session, Object body) throws Exception {
        var csrf = json(mvc.perform(get(API + "/auth/csrf").session(session)).andReturn());
        request.session(session).header(csrf.path("headerName").asText(), csrf.path("token").asText());
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        return mvc.perform(request).andReturn();
    }

    private JsonNode json(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsByteArray());
    }

    private static String token() {
        return UUID.randomUUID().toString().substring(0, 12);
    }

    public static class ProfileSelector implements ActiveProfilesResolver {
        @Override
        public String[] resolve(Class<?> testClass) {
            return new String[] {Boolean.getBoolean("stageensa.mysql.integration") ? "mysql-test" : "test"};
        }
    }
}
