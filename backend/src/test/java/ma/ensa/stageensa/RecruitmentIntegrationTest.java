package ma.ensa.stageensa;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import ma.ensa.stageensa.accounts.*;
import ma.ensa.stageensa.applications.*;
import ma.ensa.stageensa.common.*;
import ma.ensa.stageensa.conventions.DraftConvention;
import ma.ensa.stageensa.conventions.DraftConventionRepository;
import ma.ensa.stageensa.notifications.NotificationService;
import ma.ensa.stageensa.offers.*;
import ma.ensa.stageensa.referentials.*;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
    "stageensa.offers.closure-delay=PT24H", "stageensa.applications.expiration-delay=PT24H"
})
@ActiveProfiles(resolver = AccountsIntegrationTest.ProfileSelector.class)
class RecruitmentIntegrationTest {
    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    private static final LocalDate START = LocalDate.of(2027, 3, 1);
    private static final LocalDate DEADLINE = LocalDate.of(2027, 2, 15);
    @Autowired private CompteRepository accounts;
    @Autowired private FiliereRepository tracks;
    @Autowired private AnneeUniversitaireRepository years;
    @Autowired private CoordinateurRepository coordinators;
    @Autowired private EntrepriseRepository companies;
    @Autowired private EtudiantRepository students;
    @Autowired private InscriptionUniversitaireRepository enrollment;
    @Autowired private OfferService offers;
    @Autowired private OfferClosureJob closure;
    @Autowired private ApplicationService applications;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private DraftConventionRepository conventions;
    @Autowired private AcceptanceExpirationJob expiration;
    @Autowired private NotificationService notifications;
    @Autowired private ClockProvider clock;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ma.ensa.stageensa.parameters.ParametreService parameters;
    private Filiere track;
    private Filiere differentTrack;
    private AnneeUniversitaire year;
    private CustomUserDetails coordinator;
    private CustomUserDetails company;
    private CustomUserDetails student;
    private byte[] pdf;

    @BeforeEach
    void setup() throws Exception {
        clock.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
        track = tracks.save(new Filiere(token(), "Filière principale de test"));
        differentTrack = tracks.save(new Filiere(token(), "Seconde filière de test"));
        year = years.save(new AnneeUniversitaire(token(), LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 8, 31), true));
        coordinator = coordinator(track);
        company = company(true);
        student = student(track, 3);
        try (var doc = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage());
            doc.save(bytes);
            pdf = bytes.toByteArray();
        }
    }

    @AfterEach
    void resetClock() {
        clock.setClock(null);
    }

    @Test
    @org.junit.jupiter.api.condition.EnabledIfSystemProperty(named = "stageensa.mysql.integration", matches = "true")
    void changedDurationBoundsProtectNewOffersAndPreservePublishedOnes() {
        String minimum = "DUREE_STAGE_ETE_MIN";
        var twoMonths = data("Durée historique", InternshipType.STAGE_ETE, 2, Set.of(track.getId()));
        try {
            var historical = offers.create(company, twoMonths);
            offers.submit(historical.id(), company);
            offers.decide(historical.id(), coordinator, null);
            parameters.update(minimum, new ma.ensa.stageensa.parameters.ParametreService.UpdateParamRequest(
                    java.math.BigDecimal.valueOf(3)), coordinator.getCompteId());
            assertThrows(BadRequestException.class, () -> offers.create(company, twoMonths));
            assertEquals(2, offers.detail(historical.id(), company).dureeMois());
            var threeMonths = new OfferDtos.Edit("Durée actuelle", "Description de recette", null,
                    InternshipType.STAGE_ETE, 3, START, START.plusMonths(3), DEADLINE, "Technopole", "Khouribga",
                    1, year.getId(), Set.of(track.getId()), Set.of());
            assertEquals(3, offers.create(company, threeMonths).dureeMois());
            assertThrows(BadRequestException.class, () -> parameters.update("DUREE_STAGE_ETE_MAX",
                    new ma.ensa.stageensa.parameters.ParametreService.UpdateParamRequest(java.math.BigDecimal.valueOf(2)),
                    coordinator.getCompteId()));
        } finally {
            parameters.update(minimum, new ma.ensa.stageensa.parameters.ParametreService.UpdateParamRequest(
                    java.math.BigDecimal.valueOf(2)), coordinator.getCompteId());
        }
    }

    @Test
    @org.junit.jupiter.api.condition.EnabledIfSystemProperty(named = "stageensa.mysql.integration", matches = "true")
    void concurrentDurationUpdatesCannotCrossTheBounds() throws Exception {
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var minimum = workers.submit(() -> updateDuration("DUREE_PFE_MIN", 6, ready, start));
            var maximum = workers.submit(() -> updateDuration("DUREE_PFE_MAX", 4, ready, start));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            assertEquals(1, minimum.get(30, TimeUnit.SECONDS) + maximum.get(30, TimeUnit.SECONDS));
            var bounds = parameters.durationBounds(InternshipType.PFE);
            assertEquals(bounds.min(), bounds.max());
        } finally {
            changeDuration("DUREE_PFE_MIN", 4);
            changeDuration("DUREE_PFE_MAX", 6);
        }
    }

    private int updateDuration(String key, int value, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        start.await();
        try {
            changeDuration(key, value);
            return 1;
        } catch (BadRequestException rejected) {
            return 0;
        }
    }

    private void changeDuration(String key, int value) {
        parameters.update(key, new ma.ensa.stageensa.parameters.ParametreService.UpdateParamRequest(
                java.math.BigDecimal.valueOf(value)), coordinator.getCompteId());
    }

    @Test
    void validationCatalogAndPublishedFieldsFollowScope() {
        var draft = data("Filtrable", InternshipType.STAGE_ETE, 2, Set.of(track.getId()));
        assertThrows(ForbiddenException.class, () -> offers.create(company(false), draft));
        var offer = offers.create(company, draft);
        assertThrows(ResourceNotFoundException.class, () -> offers.detail(offer.id(), student));
        assertThrows(ForbiddenException.class, () -> offers.update(offer.id(), company(true), draft));
        assertThrows(ConflictException.class, () -> offers.decide(offer.id(), coordinator, null));
        offers.submit(offer.id(), company);
        assertThrows(ForbiddenException.class, () -> offers.decide(offer.id(), coordinator(differentTrack), null));
        offers.decide(offer.id(), coordinator, "Pièce à corriger");
        offers.correct(offer.id(), company);
        offers.submit(offer.id(), company);
        offers.decide(offer.id(), coordinator, null);
        assertThrows(ConflictException.class, () -> offers.update(offer.id(), company, draft));
        var permittedEdit = new OfferDtos.Edit(null, null, "Précision", null, null, null, null, DEADLINE.minusDays(1),
                null, null, null, null, null, null);
        assertEquals("Précision", offers.update(offer.id(), company, permittedEdit).descriptionComplementaire());
        var filters = new OfferDtos.Filters(offer.titre(), InternshipType.STAGE_ETE, "Khouribga",
                offer.entrepriseId(), null, null);
        assertEquals(List.of(offer.id()), offers.list(student, filters, PageRequest.of(0, 20))
                .map(OfferDtos.View::id).getContent());
        assertThrows(ResourceNotFoundException.class, () -> offers.detail(offer.id(), student(differentTrack, 5)));
        assertTrue(notifications.unreadCount(company.getCompteId()) >= 2);
    }

    @Test
    void lifecycleDocumentsInterviewsReasonsAndArchive() throws Exception {
        var offer = published(InternshipType.STAGE_INITIATION, 2);
        var rejectedStudent = student(track, 4);
        var thirdStudent = student(differentTrack, 5);
        var pfe = published(InternshipType.PFE, 2);
        assertThrows(ForbiddenException.class, () -> submit(pfe.id(), student));
        assertThrows(ForbiddenException.class, () -> submit(offer.id(), thirdStudent));
        var application = submit(offer.id(), student);
        assertThrows(ConflictException.class, () -> submit(offer.id(), student));
        assertThrows(ConflictException.class, () -> offers.delete(offer.id(), company));
        assertThrows(ForbiddenException.class, () -> applications.download(application.id(), thirdStudent, true));
        assertThrows(ForbiddenException.class, () -> applications.detail(application.id(), coordinator(differentTrack)));
        try (var stream = applications.download(application.id(), company, true).resource().getInputStream()) {
            assertArrayEquals(pdf, stream.readAllBytes());
        }
        assertThrows(ConflictException.class, () -> applications.accept(application.id(), company));
        applications.withdraw(application.id(), student);
        assertThrows(ConflictException.class, () -> submit(offer.id(), student));

        var next = submit(offer.id(), rejectedStudent);
        applications.review(next.id(), company);
        assertThrows(BadRequestException.class, () -> applications.interview(next.id(), company,
                new ApplicationDtos.InterviewRequest(NOW, InterviewMode.PRESENTIEL, "Khouribga")));
        long notices = notifications.unreadCount(rejectedStudent.getCompteId());
        var meeting = applications.interview(next.id(), company, interview());
        assertEquals(notices + 1, notifications.unreadCount(rejectedStudent.getCompteId()));
        assertThrows(ConflictException.class, () -> applications.reject(next.id(), company, "Trop tôt"));
        assertThrows(ConflictException.class, () -> applications.finishInterview(next.id(), company,
                meeting.entretien().revision(), InterviewStatus.ABSENT));
        clock.setClock(Clock.fixed(meeting.entretien().dateHeure().plusSeconds(1), ZoneOffset.UTC));
        applications.finishInterview(next.id(), company, meeting.entretien().revision(), InterviewStatus.ABSENT);
        assertThrows(ConflictException.class, () -> applications.accept(next.id(), company));
        applications.reject(next.id(), company, "Expérience différente recherchée");
        assertEquals("Expérience différente recherchée", applications.detail(next.id(), rejectedStudent).motifRefus());

        year.setCloturee(true);
        years.save(year);
        assertThrows(ConflictException.class, () -> offers.close(offer.id(), company));
        assertEquals(ApplicationStatus.REFUSEE, applications.detail(next.id(), rejectedStudent).statut());
    }

    @Test
    void concurrentDuplicateAndActiveLimit() throws Exception {
        Long offerId = published(InternshipType.STAGE_ETE, 2).id();
        assertOneConflict(() -> submit(offerId, student), () -> submit(offerId, student));
        for (int i = 0; i < 3; i++) submit(published(InternshipType.STAGE_ETE, 2).id(), student);
        Long first = published(InternshipType.STAGE_ETE, 2).id();
        Long second = published(InternshipType.STAGE_ETE, 2).id();
        assertOneConflict(() -> submit(first, student), () -> submit(second, student));
        assertEquals(5, applications.list(student, ApplicationStatus.SOUMISE, null, PageRequest.of(0, 20)).getTotalElements());
    }

    @Test
    void concurrentAcceptancesCannotTakeTheSameLastSeat() throws Exception {
        Long offer = published(InternshipType.STAGE_ETE, 1).id();
        Long first = prepareInterview(offer, student);
        Long second = prepareInterview(offer, student(track, 3));
        assertOneConflict(() -> applications.accept(first, company), () -> applications.accept(second, company));
        assertEquals(1L, offers.detail(offer, company).placesReservees());
        assertEquals(0L, offers.detail(offer, company).confirmations());
    }

    @Test
    void concurrentConfirmationsCreateOneConventionAndReleaseOtherReservation() throws Exception {
        Long offerOne = published(InternshipType.STAGE_ETE, 1).id();
        Long offerTwo = published(InternshipType.STAGE_ETE, 1).id();
        Long unrelated = published(InternshipType.STAGE_INITIATION, 1).id();
        Long first = accepted(offerOne, student);
        Long second = accepted(offerTwo, student);
        Long otherType = accepted(unrelated, student);
        assertOneConflict(() -> applications.confirm(first, student), () -> applications.confirm(second, student));
        var winner = List.of(applications.detail(first, student), applications.detail(second, student)).stream()
                .filter(a -> a.statut() == ApplicationStatus.CONFIRMEE).findFirst().orElseThrow();
        var loser = applications.detail(winner.id().equals(first) ? second : first, student);
        assertEquals(ApplicationStatus.ANNULEE, loser.statut());
        assertEquals(0L, offers.detail(loser.offreId(), company).placesReservees());
        assertEquals(OfferStatus.CLOTUREE, offers.detail(winner.offreId(), company).statut());
        assertEquals(ApplicationStatus.ACCEPTEE, applications.detail(otherType, student).statut());
        assertNotNull(winner.conventionId());
        assertEquals(winner.conventionId(), applications.confirm(winner.id(), student).conventionId());
        assertEquals(1, jdbc.queryForObject("select count(*) from convention where candidature_id in (?, ?)",
                Integer.class, first, second));
    }

    @Test
    void deadlineIsExclusiveAndExpirationCanRaceConfirmation() throws Exception {
        Long offer = published(InternshipType.STAGE_ETE, 1).id();
        Long id = accepted(offer, student);
        Instant deadline = applications.detail(id, student).confirmationDeadline();
        clock.setClock(Clock.fixed(deadline, ZoneOffset.UTC));
        assertTrue(applications.detail(id, student).expirationAtteinte());
        assertOneConflict(() -> applications.confirm(id, student), () -> { applications.expire(id); return id; });
        assertEquals(ApplicationStatus.EXPIREE, applications.detail(id, student).statut());
        assertEquals(0L, offers.detail(offer, company).placesReservees());
        long notices = notifications.unreadCount(student.getCompteId());
        expiration.expireAcceptances();
        assertEquals(notices, notifications.unreadCount(student.getCompteId()));
        clock.setClock(Clock.fixed(Instant.parse("2027-02-16T01:00:00Z"), ZoneOffset.UTC));
        assertThrows(ResourceNotFoundException.class, () -> offers.detail(offer, student));
        closure.closeDueOffers();
        assertEquals(OfferStatus.CLOTUREE, offers.detail(offer, company).statut());
    }

    @Test
    @org.junit.jupiter.api.condition.EnabledIfSystemProperty(named = "stageensa.mysql.integration", matches = "true")
    void archivingPreventsAnAlreadySelectedAcceptanceFromExpiring() throws Exception {
        Long offer = published(InternshipType.STAGE_ETE, 1).id();
        Long id = accepted(offer, student);
        var deadline = applications.detail(id, student).confirmationDeadline();
        clock.setClock(Clock.fixed(deadline, ZoneOffset.UTC));
        long studentBefore = notifications.unreadCount(student.getCompteId());
        long companyBefore = notifications.unreadCount(company.getCompteId());

        ArchiveRace.archiveWhileJobRuns(jdbc, year.getId(), expiration::expireAcceptances);
        expiration.expireAcceptances();

        assertEquals(ApplicationStatus.ACCEPTEE, applications.detail(id, student).statut());
        assertEquals(studentBefore, notifications.unreadCount(student.getCompteId()));
        assertEquals(companyBefore, notifications.unreadCount(company.getCompteId()));
    }

    @Test
    void scheduledClosureReconcilesCapacityAndPreservesArchivedOffers() {
        Long full = published(InternshipType.STAGE_ETE, 2).id();
        Long available = published(InternshipType.STAGE_ETE, 2).id();
        applications.confirm(accepted(full, student), student);
        accepted(available, student(track, 3));
        // Simule une offre importée dont la capacité est déjà atteinte.
        jdbc.update("update offre set nb_places=1 where id in (?, ?)", full, available);

        closure.closeDueOffers();
        closure.closeDueOffers();
        assertEquals(OfferStatus.CLOTUREE, offers.detail(full, company).statut());
        assertEquals(OfferStatus.PUBLIEE, offers.detail(available, company).statut());
        assertEquals(1, jdbc.queryForObject("select count(*) from notification_outbox where dedup_key=?",
                Integer.class, "CLOTURE_OFFRE_" + full));

        jdbc.update("update annee_universitaire set cloturee=true, active=false where id=?", year.getId());
        clock.setClock(Clock.fixed(Instant.parse("2027-02-16T01:00:00Z"), ZoneOffset.UTC));
        closure.closeDueOffers();
        assertEquals(OfferStatus.PUBLIEE, offers.detail(available, company).statut());
        assertEquals(0, jdbc.queryForObject("select count(*) from notification_outbox where dedup_key=?",
                Integer.class, "CLOTURE_OFFRE_" + available));
    }

    @Test
    void rollbackPreservesBothAcceptancesIfConventionInsertFails() {
        Long firstOffer = published(InternshipType.STAGE_ETE, 1).id();
        Long secondOffer = published(InternshipType.STAGE_ETE, 1).id();
        Long first = accepted(firstOffer, student);
        Long second = accepted(secondOffer, student);
        // Cette donnée de test provoque précisément la contrainte d’unicité au moment de l’insertion.
        jdbc.update("""
            insert into convention(candidature_id, date_debut, date_fin, statut, created_at, gratification_prevue)
            values (?, ?, ?, 'BROUILLON', ?, false)
            """, first, START, START.plusMonths(2), java.sql.Timestamp.from(NOW));
        assertThrows(DataIntegrityViolationException.class, () -> applications.confirm(first, student));
        assertEquals(ApplicationStatus.ACCEPTEE, applications.detail(first, student).statut());
        assertEquals(ApplicationStatus.ACCEPTEE, applications.detail(second, student).statut());
        assertEquals(OfferStatus.PUBLIEE, offers.detail(firstOffer, company).statut());
    }

    @Test
    void deleteAndSubmissionAreSerialized() throws Exception {
        Long offer = published(InternshipType.STAGE_ETE, 2).id();
        assertOneConflict(() -> submit(offer, student), () -> {
            offers.delete(offer, company);
            return offer;
        });
    }

    private void assertOneConflict(Callable<?> one, Callable<?> two) throws Exception {
        var ready = new CountDownLatch(2);
        var go = new CountDownLatch(1);
        try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = threads.submit(() -> outcome(one, ready, go));
            var b = threads.submit(() -> outcome(two, ready, go));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            go.countDown();
            assertEquals(1, a.get(30, TimeUnit.SECONDS) + b.get(30, TimeUnit.SECONDS));
        }
    }

    private static int outcome(Callable<?> operation, CountDownLatch ready, CountDownLatch go) throws Exception {
        ready.countDown();
        go.await();
        try {
            operation.call();
            return 1;
        } catch (ConflictException | ResourceNotFoundException expected) {
            return 0;
        }
    }

    private ApplicationDtos.View submit(Long offer, CustomUserDetails user) {
        return applications.submit(user, new ApplicationDtos.Submission(offer, "Message fictif"),
                new MockMultipartFile("cv", "cv.pdf", "application/pdf", pdf),
                new MockMultipartFile("lettreMotivation", "lettre.pdf", "application/pdf", pdf));
    }

    private Long prepareInterview(Long offer, CustomUserDetails user) {
        Long id = submit(offer, user).id();
        applications.review(id, company);
        var meeting = applications.interview(id, company, interview());
        clock.setClock(Clock.fixed(meeting.entretien().dateHeure().plusSeconds(1), ZoneOffset.UTC));
        applications.finishInterview(id, company, meeting.entretien().revision(), InterviewStatus.REALISE);
        return id;
    }

    private Long accepted(Long offer, CustomUserDetails user) {
        Long id = prepareInterview(offer, user);
        applications.accept(id, company);
        return id;
    }

    private ApplicationDtos.InterviewRequest interview() {
        return new ApplicationDtos.InterviewRequest(clock.now().plusSeconds(300), InterviewMode.PRESENTIEL, "Khouribga");
    }

    private OfferDtos.View published(InternshipType type, int capacity) {
        var offer = offers.create(company, data("Stage fictif", type, capacity, Set.of(track.getId())));
        offers.submit(offer.id(), company);
        return offers.decide(offer.id(), coordinator, null);
    }

    private OfferDtos.Edit data(String title, InternshipType type, int capacity, Set<Long> filieres) {
        int months = switch (type) { case STAGE_INITIATION -> 1; case STAGE_ETE -> 2; case PFE -> 4; };
        return new OfferDtos.Edit(title + " " + token(), "Description de recette", null, type, months,
                START, START.plusMonths(months), DEADLINE, "Technopole", "Khouribga", capacity,
                year.getId(), filieres, Set.of());
    }

    private CustomUserDetails coordinator(Filiere filiere) {
        var account = account(Role.COORDINATEUR);
        coordinators.save(new Coordinateur(account, filiere));
        return new CustomUserDetails(account);
    }

    private CustomUserDetails company(boolean approved) {
        var account = account(Role.ENTREPRISE);
        var company = new Entreprise(account, "Atelier fictif", "Services", "Khouribga", "Recette");
        if (approved) company.setStatutValidation(Entreprise.StatutValidation.VALIDEE);
        companies.save(company);
        if (approved) {
            for (var filiere : List.of(track, differentTrack)) {
                jdbc.update("insert into entreprise_filiere(entreprise_id,filiere_id,statut,origine) values (?,?,'VALIDEE','HERITEE')",
                        company.getId(), filiere.getId());
            }
        }
        return new CustomUserDetails(account);
    }

    private CustomUserDetails student(Filiere filiere, int grade) {
        var account = account(Role.ETUDIANT);
        var student = students.save(new Etudiant(account, token()));
        enrollment.save(new InscriptionUniversitaire(student, filiere, year, grade, grade == 5, NOW));
        return new CustomUserDetails(account);
    }

    private Compte account(Role role) {
        return accounts.save(new Compte(token() + "@example.test", "hachage-fixture", role, "Recette", "Phase 3", null, NOW));
    }

    private static String token() {
        return UUID.randomUUID().toString().substring(0, 14);
    }
}
