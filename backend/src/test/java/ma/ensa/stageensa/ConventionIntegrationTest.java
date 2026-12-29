package ma.ensa.stageensa;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import ma.ensa.stageensa.accounts.*;
import ma.ensa.stageensa.applications.*;
import ma.ensa.stageensa.common.*;
import ma.ensa.stageensa.conventions.*;
import ma.ensa.stageensa.dashboards.DashboardService;
import ma.ensa.stageensa.defenses.DefenseDtos;
import ma.ensa.stageensa.defenses.DefenseService;
import ma.ensa.stageensa.notifications.NotificationService;
import ma.ensa.stageensa.offers.*;
import ma.ensa.stageensa.parameters.ParametreService;
import ma.ensa.stageensa.referentials.*;
import ma.ensa.stageensa.security.CustomUserDetails;
import ma.ensa.stageensa.supervision.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = {
    "stageensa.offers.closure-delay=PT24H", "stageensa.applications.expiration-delay=PT24H",
    "stageensa.conventions.alert-delay=PT24H", "stageensa.reports.reminder-delay=PT24H",
    "stageensa.archive.coordinator-email=archive.phase5@example.test"
})
@ActiveProfiles("mysql-test")
@EnabledIfSystemProperty(named = "stageensa.mysql.integration", matches = "true")
class ConventionIntegrationTest {
    private static final LocalDate START = LocalDate.of(2027, 3, 1);
    private static final LocalDate END = START.plusMonths(2);
    private static final Instant NOW = Instant.parse("2027-01-10T10:00:00Z");
    @Autowired private CompteRepository accounts;
    @Autowired private FiliereRepository tracks;
    @Autowired private AnneeUniversitaireRepository years;
    @Autowired private CoordinateurRepository coordinators;
    @Autowired private EntrepriseRepository companies;
    @Autowired private EtudiantRepository students;
    @Autowired private InscriptionUniversitaireRepository enrollments;
    @Autowired private EnseignantRepository teachers;
    @Autowired private OfferService offers;
    @Autowired private ApplicationService applications;
    @Autowired private ConventionService conventions;
    @Autowired private AvenantService amendments;
    @Autowired private SupervisionService supervision;
    @Autowired private ConventionAlertJob alerts;
    @Autowired private ProgressReportReminderJob reminders;
    @Autowired private NotificationService notifications;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ClockProvider clock;
    @Autowired private PlatformTransactionManager transactions;
    @Autowired private DefenseService defenses;
    @Autowired private DashboardService dashboards;
    @Autowired private ParametreService parameters;
    private Filiere track;
    private AnneeUniversitaire year;
    private CustomUserDetails coordinator;
    private CustomUserDetails company;
    private CustomUserDetails teacher;
    private Long teacherId;
    private Long tutor;
    private byte[] fixture;
    private record Case(Long id, CustomUserDetails student) {}
    private record Juror(Long id, CustomUserDetails user) {}

    @BeforeEach
    void setup() throws Exception {
        clock.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
        track = tracks.save(new Filiere(token(), "Ingénierie fictive"));
        year = years.save(new AnneeUniversitaire(token(), LocalDate.of(2026, 9, 1), LocalDate.of(2027, 8, 31), true));
        var coord = account(Role.COORDINATEUR);
        coordinators.save(new Coordinateur(coord, track));
        coordinator = new CustomUserDetails(coord);
        var owner = account(Role.ENTREPRISE);
        var business = new Entreprise(owner, "Entreprise fictive", "Études", "Khouribga", "Contact");
        business.setStatutValidation(Entreprise.StatutValidation.VALIDEE);
        companies.save(business);
        jdbc.update("insert into entreprise_filiere(entreprise_id,filiere_id,statut,origine) values (?,?,'VALIDEE','HERITEE')",
                business.getId(), track.getId());
        company = new CustomUserDetails(owner);
        var professor = account(Role.ENSEIGNANT);
        teacherId = teachers.save(new Enseignant(professor, "Architecture", "Informatique")).getId();
        teacher = new CustomUserDetails(professor);
        tutor = conventions.createTutor(company, new ConventionDtos.TutorInput("Échantillon", "Tuteur",
                token() + "@example.test", "Ingénieur")).id();
        try (var doc = new PDDocument(); var out = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage());
            doc.save(out);
            fixture = out.toByteArray();
        }
    }

    @AfterEach
    void reset() { clock.setClock(null); }

    @Test
    void pfeReportSchedulingNotesAndVersionedCorrection() throws Exception {
        var first = pfe();
        var second = pfe();
        var other = juror();
        var third = juror();
        var code = "S-" + token();
        Long room = defenses.saveRoom(null, new DefenseDtos.RoomInput(code, "Bâtiment A", 20, true), coordinator)
                .stream().filter(r -> r.code().equals(code)).findFirst().orElseThrow().id();
        var date = Instant.parse("2027-07-10T10:00:00Z");
        var members = List.of(teacherId, other.id(), third.id());
        var firstSlot = new DefenseDtos.Schedule(first.id(), room, date, members);
        var secondSlot = new DefenseDtos.Schedule(second.id(), room(), date.plusSeconds(60), members);
        assertThrows(ConflictException.class, () -> defenses.schedule(firstSlot, coordinator));
        defenses.upload(first.id(), first.student(), pdfFixture("file"));
        defenses.upload(second.id(), second.student(), pdfFixture("file"));
        assertThrows(BadRequestException.class, () -> defenses.schedule(new DefenseDtos.Schedule(
                first.id(), room, date, List.of(teacherId, teacherId, third.id())), coordinator));
        var beforeSchedule = notificationCheckpoint();
        assertOneConflict(() -> defenses.schedule(firstSlot, coordinator), () -> defenses.schedule(secondSlot, coordinator));
        boolean firstWon = defenses.report(first.id(), first.student()).soutenanceId() != null;
        var winner = firstWon ? first : second;
        var remaining = firstWon ? second : first;
        assertRecipients("SOUTENANCE_PLANIFIEE", beforeSchedule, winner.student(), teacher, other.user(), third.user());
        var winnerView = defenses.detail(defenses.report(winner.id(), winner.student()).soutenanceId(), coordinator);
        var convocations = jdbc.queryForList("""
                select message from notification where id>? and type_evenement='SOUTENANCE_PLANIFIEE' order by message
                """, String.class, beforeSchedule.internalId());
        assertEquals(4, convocations.size());
        var expectedLocalTime = (firstWon ? date : date.plusSeconds(60))
                .atZone(java.time.ZoneId.of("Africa/Casablanca")).toLocalTime();
        for (String message : convocations) {
            assertTrue(message.contains("10/07/2027"), message);
            assertTrue(message.contains(" à " + expectedLocalTime + " (heure du Maroc)"), message);
            assertTrue(message.contains(winnerView.salle().code()), message);
            assertTrue(message.endsWith("#soutenances/" + winnerView.id()), message);
        }
        assertEquals(convocations, jdbc.queryForList("""
                select corps from notification_outbox where id>? and dedup_key like 'SOUTENANCE_PLANIFIEE%'
                order by corps
                """, String.class, beforeSchedule.outboxId()));
        defenses.schedule(new DefenseDtos.Schedule(remaining.id(), room, winnerView.dateHeureFin(), members), coordinator);
        assertEquals(2,dashboards.teacher(teacher).etudiantsEncadres());
        assertEquals(2,dashboards.teacher(other.user()).soutenancesAVenir());
        assertEquals(2,dashboards.company(company).stagiaires());
        assertThrows(ForbiddenException.class, () -> dashboards.company(winner.student()));
        assertThrows(ForbiddenException.class, () -> dashboards.teacher(company));
        assertThrows(ForbiddenException.class, () -> defenses.downloadReport(winner.id(), juror().user()));
        assertNotNull(defenses.downloadReport(winner.id(), other.user()));
        assertThrows(ConflictException.class, () -> defenses.grade(winnerView.id(), other.user(), BigDecimal.TEN));
        date(LocalDate.of(2027,7,11));
        supervision.evaluate(winner.id(), company, evaluation(winner));
        defenses.grade(winnerView.id(), teacher, new BigDecimal("12"));
        defenses.grade(winnerView.id(), other.user(), new BigDecimal("14"));
        defenses.grade(winnerView.id(), third.user(), new BigDecimal("16"));
        var publications = parallel(() -> defenses.validate(winnerView.id(), coordinator),
                () -> defenses.validate(winnerView.id(), coordinator));
        var published = publications.getFirst();
        assertEquals(1,published.resultat().version());
        assertEquals(published.resultat(),publications.getLast().resultat());
        assertEquals(1,jdbc.queryForObject("select count(*) from proces_verbal where soutenance_id=?",
                Integer.class,winnerView.id()));
        assertEquals(new BigDecimal("14.40"), published.resultat().noteFinale());
        assertThrows(ConflictException.class, () -> defenses.grade(winnerView.id(), other.user(), BigDecimal.TEN));
        var original = defenses.downloadPv(winnerView.id(), 1, winner.student()).content().getContentAsByteArray();
        long coordinatorUnread = notifications.unreadCount(coordinator.getCompteId());
        var correction = defenses.requestCorrection(winnerView.id(), other.user(),
                new DefenseDtos.CorrectionInput(null, new BigDecimal("16"), "Erreur de transcription")).corrections().getFirst();
        assertEquals(coordinatorUnread + 1, notifications.unreadCount(coordinator.getCompteId()));
        long jurorUnread = notifications.unreadCount(other.user().getCompteId());
        var revised = defenses.decideCorrection(winnerView.id(), correction.id(), coordinator, null);
        assertEquals(jurorUnread + 2, notifications.unreadCount(other.user().getCompteId()));
        assertEquals(2, revised.resultat().version());
        assertEquals(new BigDecimal("14.80"), revised.resultat().noteFinale());
        assertArrayEquals(original, defenses.downloadPv(winnerView.id(), 1, winner.student()).content().getContentAsByteArray());
        assertEquals(2, dashboards.coordinator(coordinator, year.getId()).places());
        assertEquals(2, dashboards.coordinator(coordinator, year.getId()).etudiants());
        assertNotNull(dashboards.export(coordinator,year.getId(),"defenses"));
        assertThrows(ForbiddenException.class, () -> dashboards.close(year.getId(),coordinator,"Hors habilitation"));
        var archivist = accounts.findByEmailIgnoreCase("archive.phase5@example.test").orElseGet(() -> {
            var account = accounts.save(new Compte("archive.phase5@example.test","fixture",Role.COORDINATEUR,
                    "Démo","Archives",null,NOW));
            coordinators.save(new Coordinateur(account,track));
            return account;
        });
        var closing = new CountDownLatch(1);
        var mutationStarted = new CountDownLatch(1);
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var close = workers.submit(() -> new TransactionTemplate(transactions).execute(status -> {
                var result = dashboards.close(year.getId(),new CustomUserDetails(archivist),"Fin de recette");
                closing.countDown();
                try {
                    assertTrue(mutationStarted.await(10,TimeUnit.SECONDS));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(ex);
                }
                return result;
            }));
            var mutation = workers.submit(() -> {
                assertTrue(closing.await(10,TimeUnit.SECONDS));
                mutationStarted.countDown();
                return assertThrows(ConflictException.class, () -> defenses.requestCorrection(winnerView.id(),third.user(),
                        new DefenseDtos.CorrectionInput(null,new BigDecimal("17"),"Année en cours de clôture")));
            });
            assertEquals(Map.of("cloturee",true),close.get(30,TimeUnit.SECONDS));
            assertNotNull(mutation.get(30,TimeUnit.SECONDS));
        }
        assertEquals(2, dashboards.coordinator(coordinator, year.getId()).places());
        assertThrows(ConflictException.class, () -> defenses.requestCorrection(winnerView.id(), third.user(),
                new DefenseDtos.CorrectionInput(null, new BigDecimal("17"), "Année close")));
    }

    @Test
    void simultaneousReservationsWithDistinctJuriesCannotShareARoom() throws Exception {
        var first = pfe();
        var otherSupervisor = juror();
        var second = pfe(otherSupervisor.id());
        defenses.upload(first.id(), first.student(), pdfFixture("file"));
        defenses.upload(second.id(), second.student(), pdfFixture("file"));
        var sharedRoom = room();
        var time = Instant.parse("2027-07-10T10:00:00Z");
        var firstSlot = new DefenseDtos.Schedule(first.id(), sharedRoom, time,
                List.of(teacherId, juror().id(), juror().id()));
        var secondSlot = new DefenseDtos.Schedule(second.id(), sharedRoom, time,
                List.of(otherSupervisor.id(), juror().id(), juror().id()));
        assertOneConflict(() -> defenses.schedule(firstSlot, coordinator),
                () -> defenses.schedule(secondSlot, coordinator));
        assertEquals(1, jdbc.queryForObject("select count(*) from soutenance where salle_id = ?",
                Integer.class, sharedRoom));
    }

    private Long room() {
        var code = "S-" + token();
        return defenses.saveRoom(null, new DefenseDtos.RoomInput(code, "Bâtiment A", 20, true), coordinator)
                .stream().filter(r -> r.code().equals(code)).findFirst().orElseThrow().id();
    }

    @Test
    void fullLifecycleSignedPdfReportsCommentsAndEvaluation() throws Exception {
        var c = draft();
        assertThrows(ConflictException.class, () -> conventions.submit(c.id(), company));
        var owner = c.student();
        assertThrows(ForbiddenException.class, () -> conventions.detail(c.id(), teacher));
        fill(c, "Stage d’été", "Évaluation et études. ".repeat(245));
        conventions.submit(c.id(), company);
        conventions.reject(c.id(), coordinator, "Préciser les missions");
        conventions.correct(c.id(), company);
        conventions.submit(c.id(), company);
        var valid = conventions.approve(c.id(), coordinator);
        assertTrue(valid.numero().matches("CONV-2027-[0-9]{4}"));
        var bytes = pdf(c, owner, false);
        try (var doc = Loader.loadPDF(bytes)) {
            assertTrue(doc.getNumberOfPages() >= 2);
            assertTrue(new PDFTextStripper().getText(doc).contains("Stage d’été"));
        }
        assertThrows(ConflictException.class, () -> conventions.sign(c.id(), coordinator));
        conventions.assign(c.id(), teacherId, coordinator);
        assertThrows(BadRequestException.class, () -> conventions.uploadSigned(c.id(), owner,
                new MockMultipartFile("file","faux.pdf","application/pdf",new byte[]{1,2,3})));
        conventions.uploadSigned(c.id(), company, pdfFixture("file"));
        assertEquals(ConventionStatus.SIGNEE, conventions.sign(c.id(), coordinator).statut());
        assertEquals(ConventionStatus.SIGNEE, conventions.sign(c.id(), coordinator).statut());
        assertThrows(ConflictException.class, () -> fill(c, "Réécriture interdite", "Autres missions"));
        assertThrows(ConflictException.class, () -> conventions.cancel(c.id(), coordinator, "Interdit après signature"));

        date(START);
        var report = supervision.upload(c.id(), owner, new SupervisionDtos.ReportInput("Première synthèse", "Réalisations"), pdfFixture("file"));
        assertThrows(ForbiddenException.class, () -> supervision.comment(report.id(),
                new CustomUserDetails(account(Role.ENSEIGNANT)), "Hors périmètre"));
        assertThrows(ForbiddenException.class, () -> supervision.download(report.id(),
                new CustomUserDetails(account(Role.ETUDIANT))));
        supervision.comment(report.id(), teacher, "Bonne synthèse");
        assertEquals(2, supervision.comment(report.id(), company, "Objectifs à poursuivre").commentaires().size());
        assertThrows(ConflictException.class, () -> supervision.evaluate(c.id(), company, evaluation(c)));
        date(END.plusDays(1));
        assertOneConflict(() -> supervision.evaluate(c.id(), company, evaluation(c)),
                () -> supervision.evaluate(c.id(), company, evaluation(c)));
        var result = supervision.followup(c.id(), owner).evaluation();
        assertEquals(0, result.noteFinale().compareTo(new BigDecimal("15.00")));
        assertEquals("BIEN", result.mention());
        date(END.plusDays(16));
        assertThrows(ConflictException.class, () -> supervision.upload(c.id(), owner,
                new SupervisionDtos.ReportInput("Trop tard", null), pdfFixture("file")));
    }

    @Test
    void amendmentChangesEffectiveTermsAndPreservesBothPdfSnapshots() throws Exception {
        var c = validCase();
        conventions.assign(c.id(), teacherId, coordinator);
        conventions.uploadSigned(c.id(), c.student(), pdfFixture("file"));
        conventions.sign(c.id(), coordinator);
        var original = pdf(c, c.student(), false);
        var signed = pdf(c, c.student(), true);
        var request = new AvenantService.Input("Nouvelles missions", "Besoin du service",
                new ConventionDtos.Details("Conditions révisées", "Livrer la version révisée", START, END, true, new BigDecimal("400")));
        var amendment = amendments.create(c.id(), company, request);
        amendments.submit(c.id(), amendment.id(), company);
        amendments.decide(c.id(), amendment.id(), coordinator, null);
        assertEquals("Conditions révisées", conventions.detail(c.id(), c.student()).dossier().sujet());
        assertArrayEquals(original, pdf(c, c.student(), false));
        assertArrayEquals(signed, pdf(c, c.student(), true));
        year.setCloturee(true);
        years.save(year);
        assertThrows(ConflictException.class, () -> amendments.create(c.id(), company, request));
    }

    @Test
    void approvalIsSerializedAndCivilYearSequenceIsUnique() throws Exception {
        var first = submitted();
        assertOneConflict(() -> conventions.approve(first.id(), coordinator), () -> conventions.approve(first.id(), coordinator));
        var second = submitted();
        var third = submitted();
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = workers.submit(() -> conventions.approve(second.id(), coordinator));
            var b = workers.submit(() -> conventions.approve(third.id(), coordinator));
            assertNotEquals(a.get(30, TimeUnit.SECONDS).numero(), b.get(30, TimeUnit.SECONDS).numero());
        }
    }

    @Test
    void approvalRollbackRestoresConventionSequenceAuditAndNotification() {
        var c = submitted();
        var before = jdbc.queryForObject("select max(dernier) from sequence_convention where annee = 2027", Integer.class);
        long unread = notifications.unreadCount(c.student().getCompteId());
        assertThrows(IllegalStateException.class, () -> new TransactionTemplate(transactions).executeWithoutResult(tx -> {
            assertNotNull(conventions.approve(c.id(), coordinator).numero());
            throw new IllegalStateException("Échec fictif après production du document");
        }));
        var restored = conventions.detail(c.id(), c.student());
        assertEquals(ConventionStatus.A_VALIDER, restored.statut());
        assertNull(restored.numero());
        assertFalse(restored.pdfDisponible());
        assertEquals(before, jdbc.queryForObject("select max(dernier) from sequence_convention where annee = 2027", Integer.class));
        assertEquals(0, jdbc.queryForObject("""
                select count(*) from historique_validation where entite_type = 'CONVENTION' and entite_id = ?
                """, Integer.class, c.id()));
        assertEquals(unread, notifications.unreadCount(c.student().getCompteId()));
    }

    @Test
    void cancellationRacesSignatureWithoutChangingApplication() throws Exception {
        var c = validCase();
        conventions.assign(c.id(), teacherId, coordinator);
        conventions.uploadSigned(c.id(), c.student(), pdfFixture("file"));
        assertOneConflict(() -> conventions.sign(c.id(), coordinator),
                () -> conventions.cancel(c.id(), coordinator, "Annulation fictive"));
        var result = conventions.detail(c.id(), c.student());
        assertTrue(List.of(ConventionStatus.SIGNEE, ConventionStatus.ANNULEE).contains(result.statut()));
        assertEquals(ApplicationStatus.CONFIRMEE, applications.detail(result.candidatureId(), c.student()).statut());
    }

    @Test
    void competingAssignmentsCannotExceedTeacherCapacity() throws Exception {
        var cases = new ArrayList<Case>();
        for (int i = 0; i < 9; i++) cases.add(validCase());
        for (int i = 0; i < 7; i++) conventions.assign(cases.get(i).id(), teacherId, coordinator);
        assertOneConflict(() -> conventions.assign(cases.get(7).id(), teacherId, coordinator),
                () -> conventions.assign(cases.get(8).id(), teacherId, coordinator));
        var load = conventions.supervisors(cases.getFirst().id(), coordinator).stream()
                .filter(t -> t.id().equals(teacherId)).findFirst().orElseThrow();
        assertEquals(8, load.charge());
    }

    @Test
    void academicNumericParametersArePersistedAndEditableByTheCoordinator() {
        var values = Map.ofEntries(
                Map.entry("DUREE_STAGE_INITIATION_MIN", "2"), Map.entry("DUREE_STAGE_INITIATION_MAX", "2"),
                Map.entry("DUREE_STAGE_ETE_MIN", "3"), Map.entry("DUREE_STAGE_ETE_MAX", "3"),
                Map.entry("DUREE_PFE_MIN", "5"), Map.entry("DUREE_PFE_MAX", "5"),
                Map.entry("CANDIDATURES_ACTIVES_MAX", "6"), Map.entry("CONFIRMATION_DELAI_JOURS", "6"),
                Map.entry("ENCADREMENT_MAX_PAR_ENSEIGNANT", "9"), Map.entry("CONVENTION_ALERTE_JOURS", "6"),
                Map.entry("RAPPORT_AVANCEMENT_FREQUENCE_JOURS", "14"),
                Map.entry("RAPPORT_AVANCEMENT_DEPOT_APRES_FIN_JOURS", "14"),
                Map.entry("RAPPORT_FINAL_TAILLE_MAX_MO", "19"), Map.entry("SOUTENANCE_DUREE_MINUTES", "44"),
                Map.entry("NOTE_POIDS_JURY", "0.55"));
        new TransactionTemplate(transactions).executeWithoutResult(transaction -> {
            for (var entry : values.entrySet()) {
                var value = new BigDecimal(entry.getValue());
                parameters.update(entry.getKey(), new ParametreService.UpdateParamRequest(value),
                        coordinator.getCompteId());
                transaction.flush();
                assertParameter(entry.getKey(), value);
            }
            assertParameter("NOTE_POIDS_TUTEUR", new BigDecimal("0.45"));
            transaction.setRollbackOnly();
        });
    }

    private void assertParameter(String key, BigDecimal value) {
        var stored = jdbc.queryForObject("select valeur_numerique from parametre_config where cle = ?",
                BigDecimal.class, key);
        assertNotNull(stored, key);
        assertEquals(0, value.compareTo(stored), key);
    }

    @Test
    void changesToMentionThresholdsApplyOnlyToNewlyValidatedConventions() {
        String key = "NOTE_SEUIL_BIEN";
        var existing = validCase();
        var original = parameters.gradeThresholds().bien();
        try {
            assertThrows(BadRequestException.class, () -> parameters.update(key,
                    new ParametreService.UpdateParamRequest(new BigDecimal("16")), coordinator.getCompteId()));
            assertThrows(BadRequestException.class, () -> parameters.update("NOTE_SEUIL_ADMISSION",
                    new ParametreService.UpdateParamRequest(new BigDecimal("12")), coordinator.getCompteId()));
            parameters.update(key, new ParametreService.UpdateParamRequest(new BigDecimal("15.50")), coordinator.getCompteId());
            var recent = validCase();
            for (var stage : List.of(existing, recent)) {
                conventions.assign(stage.id(), teacherId, coordinator);
                conventions.uploadSigned(stage.id(), stage.student(), pdfFixture("file"));
                conventions.sign(stage.id(), coordinator);
            }
            date(END.plusDays(1));
            var existingResult = supervision.evaluate(existing.id(), company, evaluation(existing));
            var recentResult = supervision.evaluate(recent.id(), company, evaluation(recent));
            assertEquals(new BigDecimal("15.00"), existingResult.noteFinale());
            assertEquals(existingResult.noteFinale(), recentResult.noteFinale());
            assertEquals("BIEN", existingResult.mention());
            assertEquals("ASSEZ_BIEN", recentResult.mention());
        } finally {
            parameters.update(key, new ParametreService.UpdateParamRequest(original), coordinator.getCompteId());
        }
    }

    @Test
    void archivingPreventsAnAlreadySelectedUnsignedConventionAlert() throws Exception {
        var c = validCase();
        date(START.minusDays(7));
        long before = notifications.unreadCount(coordinator.getCompteId());
        ArchiveRace.archiveWhileJobRuns(jdbc, year.getId(), alerts::run);
        alerts.run();
        assertEquals(before, notifications.unreadCount(coordinator.getCompteId()));
        assertTrue(conventions.document(c.id(), c.student(), false).content().exists());
    }

    @Test
    void archivingPreventsAnAlreadySelectedProgressReminder() throws Exception {
        var c = pfe();
        date(START.plusDays(16));
        long studentBefore = notifications.unreadCount(c.student().getCompteId());
        long teacherBefore = notifications.unreadCount(teacher.getCompteId());
        ArchiveRace.archiveWhileJobRuns(jdbc, year.getId(), reminders::run);
        reminders.run();
        assertEquals(studentBefore, notifications.unreadCount(c.student().getCompteId()));
        assertEquals(teacherBefore, notifications.unreadCount(teacher.getCompteId()));
        assertTrue(supervision.followup(c.id(), c.student()).retard());
    }

    @Test
    void recurringAlertsAreIdempotentAndDeadlinesApply() throws Exception {
        var c = validCase();
        date(START.minusDays(7));
        long before = notifications.unreadCount(coordinator.getCompteId());
        parallel(() -> {alerts.run(); return true;}, () -> {alerts.run(); return true;});
        assertEquals(before + 1, notifications.unreadCount(coordinator.getCompteId()));
        assertOutboxRecipients("CONVENTION_ALERTE_" + c.id() + "_", 0, coordinator);
        conventions.assign(c.id(), teacherId, coordinator);
        conventions.uploadSigned(c.id(), c.student(), pdfFixture("file"));
        conventions.sign(c.id(), coordinator);
        long studentBefore = notifications.unreadCount(c.student().getCompteId());
        long teacherBefore = notifications.unreadCount(teacher.getCompteId());
        date(START.plusDays(16));
        assertTrue(supervision.followup(c.id(), c.student()).retard());
        parallel(() -> {reminders.run(); return true;}, () -> {reminders.run(); return true;});
        assertEquals(studentBefore + 1, notifications.unreadCount(c.student().getCompteId()));
        assertEquals(teacherBefore + 1, notifications.unreadCount(teacher.getCompteId()));
        assertOutboxRecipients("RAPPORT_RETARD_" + c.id() + "_", 0, c.student(), teacher);
        date(START);
        assertThrows(ConflictException.class, () -> conventions.uploadSigned(c.id(), c.student(), pdfFixture("file")));
    }

    private SupervisionDtos.EvaluationInput evaluation(Case c) {
        var scores = supervision.criteria(c.id(), company).stream()
                .collect(Collectors.toMap(SupervisionDtos.Criteria::id, ignored -> new BigDecimal("15.00")));
        return new SupervisionDtos.EvaluationInput("Travail satisfaisant", scores);
    }

    private Case validCase() {
        var row = submitted();
        var beforeApproval = notificationCheckpoint();
        conventions.approve(row.id(), coordinator);
        assertRecipients("CONVENTION_VALIDEE", beforeApproval, row.student(), company);
        return row;
    }

    private Case submitted() {
        var row = draft();
        fill(row, "Sujet démonstration", "Missions de démonstration");
        conventions.submit(row.id(), company);
        return row;
    }

    private ConventionDtos.View fill(Case row, String subject, String tasks) {
        return conventions.update(row.id(), company, new ConventionDtos.Edit(tutor,
                new ConventionDtos.Details(subject, tasks, START, END, false, null)));
    }

    private Case draft() {
        return draft(InternshipType.STAGE_ETE, 2);
    }

    private Case pfe() {
        return pfe(teacherId);
    }

    private Case pfe(Long supervisorId) {
        var row = draft(InternshipType.PFE,4);
        conventions.update(row.id(),company,new ConventionDtos.Edit(tutor,
                new ConventionDtos.Details("Projet final","Missions du PFE",START,START.plusMonths(4),false,null)));
        conventions.submit(row.id(),company);
        conventions.approve(row.id(),coordinator);
        conventions.assign(row.id(),supervisorId,coordinator);
        conventions.uploadSigned(row.id(),row.student(),pdfFixture("file"));
        conventions.sign(row.id(),coordinator);
        return row;
    }

    private Juror juror() {
        var account = account(Role.ENSEIGNANT);
        return new Juror(teachers.save(new Enseignant(account,"Ingénierie","Informatique")).getId(),
                new CustomUserDetails(account));
    }

    private Case draft(InternshipType type, int months) {
        var account = account(Role.ETUDIANT);
        var student = new CustomUserDetails(account);
        var record = students.save(new Etudiant(account, token()));
        boolean finalYear = type == InternshipType.PFE;
        enrollments.save(new InscriptionUniversitaire(record, track, year, finalYear ? 5 : 3, finalYear, NOW));
        var offer = offers.create(company, new OfferDtos.Edit("Offre " + token(), "Offre fictive", null, type,
                months, START, START.plusMonths(months), START.minusDays(10), "Technopole", "Khouribga", 1,
                year.getId(), Set.of(track.getId()), Set.of()));
        offers.submit(offer.id(), company);
        var beforeValidation = notificationCheckpoint();
        offers.decide(offer.id(), coordinator, null);
        assertRecipients("OFFRE_VALIDEE", beforeValidation, company);
        var c = applications.submit(student, new ApplicationDtos.Submission(offer.id(), null),
                pdfFixture("cv"), pdfFixture("lettreMotivation"));
        applications.review(c.id(), company);
        var beforeInterview = notificationCheckpoint();
        var meeting = applications.interview(c.id(), company, new ApplicationDtos.InterviewRequest(clock.now().plusSeconds(300),
                InterviewMode.PRESENTIEL, "Khouribga"));
        assertRecipients("ENTRETIEN_PLANIFIE", beforeInterview, student);
        clock.setClock(Clock.fixed(meeting.entretien().dateHeure().plusSeconds(1), ZoneOffset.UTC));
        applications.finishInterview(c.id(), company, meeting.entretien().revision(), InterviewStatus.REALISE);
        var beforeAcceptance = notificationCheckpoint();
        applications.accept(c.id(), company);
        assertRecipients("CANDIDATURE_ACCEPTEE", beforeAcceptance, student);
        return new Case(applications.confirm(c.id(), student).conventionId(), student);
    }

    private record NotificationCheckpoint(long internalId, long outboxId) {}

    private NotificationCheckpoint notificationCheckpoint() {
        return new NotificationCheckpoint(
                jdbc.queryForObject("select coalesce(max(id), 0) from notification", Long.class),
                jdbc.queryForObject("select coalesce(max(id), 0) from notification_outbox", Long.class));
    }

    private void assertRecipients(String event, NotificationCheckpoint before, CustomUserDetails... expected) {
        var accounts = Arrays.stream(expected).map(CustomUserDetails::getCompteId).sorted().toList();
        assertEquals(accounts, jdbc.queryForList("""
                select destinataire_compte_id from notification
                where id > ? and type_evenement = ? order by destinataire_compte_id
                """, Long.class, before.internalId(), event), event + " dans l’application");
        assertOutboxRecipients(event + "_", before.outboxId(), expected);
    }

    private void assertOutboxRecipients(String prefix, long afterId, CustomUserDetails... expected) {
        var emails = Arrays.stream(expected).map(CustomUserDetails::getUsername).sorted().toList();
        assertEquals(emails, jdbc.queryForList("""
                select destinataire_email from notification_outbox
                where id > ? and left(dedup_key, ?) = ? order by destinataire_email
                """, String.class, afterId, prefix.length(), prefix), prefix + " dans l’outbox");
    }

    private byte[] pdf(Case c, CustomUserDetails user, boolean signed) throws Exception {
        try (var stream = conventions.document(c.id(), user, signed).content().getInputStream()) {
            return stream.readAllBytes();
        }
    }

    private MockMultipartFile pdfFixture(String part) {
        return new MockMultipartFile(part, "demonstration.pdf", "application/pdf", fixture);
    }

    private void date(LocalDate day) { clock.setClock(Clock.fixed(day.atTime(12,0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)); }
    private Compte account(Role role) {
        return accounts.save(new Compte(token() + "@example.test", "fixture", role, "Démo", "Recette", null, NOW));
    }
    private static String token() { return UUID.randomUUID().toString().substring(0, 14); }

    private void assertOneConflict(Callable<?> first, Callable<?> second) throws Exception {
        int[] result = parallel(() -> outcome(first), () -> outcome(second)).stream().mapToInt(Integer::intValue).toArray();
        assertEquals(1, result[0] + result[1]);
    }

    private static int outcome(Callable<?> call) throws Exception {
        try { call.call(); return 1; }
        catch (ConflictException expected) { return 0; }
    }

    private static <T> List<T> parallel(Callable<T> first, Callable<T> second) throws Exception {
        var ready = new CountDownLatch(2);
        var go = new CountDownLatch(1);
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = workers.submit(() -> {ready.countDown(); go.await(); return first.call();});
            var b = workers.submit(() -> {ready.countDown(); go.await(); return second.call();});
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            go.countDown();
            return List.of(a.get(40, TimeUnit.SECONDS), b.get(40, TimeUnit.SECONDS));
        }
    }
}
