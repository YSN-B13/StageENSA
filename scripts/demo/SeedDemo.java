import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import ma.ensa.stageensa.StageEnsaApplication;
import ma.ensa.stageensa.accounts.*;
import ma.ensa.stageensa.applications.*;
import ma.ensa.stageensa.common.ClockProvider;
import ma.ensa.stageensa.conventions.*;
import ma.ensa.stageensa.dashboards.DashboardService;
import ma.ensa.stageensa.defenses.*;
import ma.ensa.stageensa.notifications.NotificationService;
import ma.ensa.stageensa.offers.*;
import ma.ensa.stageensa.referentials.ReferentialService;
import ma.ensa.stageensa.security.CustomUserDetails;
import ma.ensa.stageensa.security.CustomUserDetailsService;
import ma.ensa.stageensa.supervision.*;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.config.TaskManagementConfigUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.multipart.MultipartFile;

class SeedDemo {
    private static final LocalDate REFERENCE = LocalDate.of(2026, 12, 26);
    private static final String DOMAIN = "@example.test";
    private static final String PASSWORD = "StageENSA-Fictif-2027!";
    private static final Pattern TARGET = Pattern.compile(
            "jdbc:mysql://(127[.]0[.]0[.]1|localhost|mysql):([0-9]{1,5})/(stageensa_dev|stageensa_demo(?:_[a-z0-9]{1,20})?)");
    private final ConfigurableApplicationContext context;
    private final JdbcTemplate jdbc;
    private final ClockProvider clock;
    private final AccountService accounts;
    private final ProfileService profiles;
    private final OfferService offers;
    private final ApplicationService applications;
    private final ConventionService conventions;
    private final SupervisionService supervision;
    private final DefenseService defenses;
    private final List<Actor> coordinators = new ArrayList<>();
    private final List<List<Actor>> teachers = new ArrayList<>();
    private final List<Company> companies = new ArrayList<>();
    private final List<Long> rooms = new ArrayList<>();
    private final List<Opening> openings = new ArrayList<>();
    private final List<Actor> participants = new ArrayList<>();

    private record Actor(CustomUserDetails user, Long id, String name, String email) {}
    private record Company(Actor actor, String name, String city, String description, long tutor) {}
    private record Opening(long id, Company company, String title, String missions, InternshipType type,
                           LocalDate start, LocalDate end) {}
    private enum Outcome { SUBMITTED, REVIEW, REJECT, FUTURE_INTERVIEW, ACCEPT, CONFIRM }

    public static void main(String[] args) throws Exception {
        String target = required("STAGEENSA_DEMO_DB_URL");
        var matcher = TARGET.matcher(target);
        if (!matcher.matches() || ("stageensa_dev".equals(matcher.group(3))
                && (!Set.of("localhost", "127.0.0.1").contains(matcher.group(1)) || !"3306".equals(matcher.group(2))))) {
            throw new IllegalArgumentException("Schéma refusé. Utilisez un schéma stageensa_demo dédié ou stageensa_dev sur la boucle locale :3306.");
        }
        String profile = System.getenv("SPRING_PROFILES_ACTIVE");
        if (profile != null && !Set.of("", "dev", "mysql").contains(profile)) {
            throw new IllegalStateException("Le profil courant interdit le seed de démonstration.");
        }
        String expectedServer = UUID.fromString(required("STAGEENSA_DEMO_SERVER_UUID")).toString();
        String url = target + "?connectionTimeZone=UTC";
        String user = required("STAGEENSA_DEMO_DB_USER");
        String password = required("STAGEENSA_DEMO_DB_PASSWORD");
        Path documents = Path.of(required("STAGEENSA_DEMO_DOCUMENTS")).toAbsolutePath().normalize();
        try (var guard = DriverManager.getConnection(url, user, password); var statement = guard.createStatement()) {
            try (var identity = statement.executeQuery("select concat(database(), '/', @@server_uuid)")) {
                if (!identity.next() || !identity.getString(1).equals(matcher.group(3) + "/" + expectedServer)) {
                    throw new IllegalStateException("Identité MySQL différente de la cible explicite.");
                }
            }
            if (args.length == 1 && args[0].equals("--verifier-donnees-fictives")) {
                VerifyDemo.check(guard, documents);
                return;
            }
            if (args.length != 1 || !args[0].equals("--charger-donnees-fictives")) {
                throw new IllegalArgumentException("Mode de démonstration non reconnu.");
            }
            try (var lock = statement.executeQuery("select get_lock(concat('stageensa-demo/', database()), 0)")) {
                if (!lock.next() || lock.getInt(1) != 1) throw new IllegalStateException("Un seed est déjà en cours.");
            }
            try (var tables = statement.executeQuery("select count(*) from information_schema.tables where table_schema=database()")) {
                tables.next();
                if (tables.getInt(1) != 0) throw new IllegalStateException("Le schéma de démonstration doit être vide.");
            }
            Files.createDirectories(documents);
            try (var entries = Files.list(documents)) {
                if (entries.findAny().isPresent()) throw new IllegalStateException("Le stockage de démonstration doit être vide.");
            }

            System.setProperty("spring.datasource.username", user);
            System.setProperty("spring.datasource.password", password);
            var app = new SpringApplication(StageEnsaApplication.class);
            // Les jobs du runtime utiliseraient l'horloge historique entre deux opérations du seed.
            app.addInitializers(application -> application.addBeanFactoryPostProcessor(factory ->
                    ((BeanDefinitionRegistry) factory).removeBeanDefinition(TaskManagementConfigUtils.SCHEDULED_ANNOTATION_PROCESSOR_BEAN_NAME)));
            try (var context = app.run("--spring.config.location=classpath:/application.properties",
                    "--spring.profiles.active=dev", "--spring.datasource.url=" + url,
                    "--spring.flyway.enabled=true", "--spring.flyway.clean-disabled=true",
                    "--stageensa.bootstrap.enabled=false", "--stageensa.mail.enabled=false",
                    "--server.address=127.0.0.1", "--server.port=0",
                    "--stageensa.archive.coordinator-email=coord.iid" + DOMAIN,
                    "--stageensa.upload.dir=" + documents)) {
                new SeedDemo(context).run();
                VerifyDemo.check(guard, documents);
            } finally {
                System.clearProperty("spring.datasource.username");
                System.clearProperty("spring.datasource.password");
            }
        }
    }

    private SeedDemo(ConfigurableApplicationContext context) {
        this.context = context;
        jdbc = context.getBean(JdbcTemplate.class);
        clock = context.getBean(ClockProvider.class);
        accounts = context.getBean(AccountService.class);
        profiles = context.getBean(ProfileService.class);
        offers = context.getBean(OfferService.class);
        applications = context.getBean(ApplicationService.class);
        conventions = context.getBean(ConventionService.class);
        supervision = context.getBean(SupervisionService.class);
        defenses = context.getBean(DefenseService.class);
    }

    private void run() throws Exception {
        at(LocalDate.of(2025, 8, 20));
        jdbc.update("delete from filiere where code not in ('IID', 'GI')");
        jdbc.update("""
                insert into annee_universitaire (libelle, date_debut, date_fin, active, cloturee)
                values ('2025-2026', '2025-09-01', '2026-07-31', true, false)
                """);
        addCoordinator("IID", "Amina", "El Karti");
        addCoordinator("GI", "Jalal", "Bennani");
        addOrganizations();
        for (String code : List.of("A-112", "B-204", "C-105", "D-301")) {
            var room = new DefenseDtos.RoomInput(code, "Bâtiment " + code.charAt(0), 24 + rooms.size() * 8, true);
            rooms.add(defenses.saveRoom(null, room, coordinators.getFirst().user()).stream()
                    .filter(value -> value.code().equals(code)).findFirst().orElseThrow().id());
        }

        var historicalDate = LocalDate.of(2025, 11, 10);
        for (int track = 0; track < 2; track++) seedCohort(track, historicalDate, true);
        at(LocalDate.of(2026, 8, 22));
        for (Opening opening : openings) offers.closeIfDue(opening.id());
        context.getBean(DashboardService.class).close(year(true), coordinators.getFirst().user(),
                "Clôture des placements et jurys de l'année 2025-2026.");
        var activeDate = LocalDate.of(2026, 8, 24);
        for (int track = 0; track < 2; track++) seedCohort(track, activeDate, false);
        at(REFERENCE);
        for (Opening opening : openings) offers.closeIfDue(opening.id());

        var notifications = context.getBean(NotificationService.class);
        for (Actor actor : participants) {
            var page = notifications.listForUser(actor.user().getCompteId(), false, PageRequest.of(0, 3));
            if (!page.isEmpty()) notifications.markAsRead(page.getContent().getLast().getId(), actor.user().getCompteId());
        }
    }

    private void addCoordinator(String track, String first, String last) {
        String email = "coord." + track.toLowerCase(Locale.ROOT) + DOMAIN;
        var accounts = context.getBean(CompteRepository.class);
        var hash = context.getBean(PasswordEncoder.class).encode(PASSWORD);
        var account = accounts.save(new Compte(email, hash, Role.COORDINATEUR, last, first, null, clock.now()));
        var filiere = context.getBean(ReferentialService.class).getFiliereOrThrow(track(track));
        context.getBean(CoordinateurRepository.class).save(new Coordinateur(account, filiere));
        coordinators.add(actor(account.getId(), first, last, email));
    }

    private void addOrganizations() {
        for (int track = 0; track < 2; track++) {
            List<Actor> group = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                var fields = DemoData.TEACHERS.get(5 * track + i).split("[|]");
                String email = email("enseignant", 5 * track + i);
                var teacher = accounts.createTeacher(new AccountDtos.CreateTeacherRequest(email, PASSWORD, fields[1],
                        fields[0], null, fields[2], track == 0 ? "Mathématiques et informatique" : "Génie informatique"),
                        coordinators.get(track).user().getCompteId());
                group.add(actor(teacher.enseignantId(), fields[0], fields[1], email));
            }
            teachers.add(group);
        }
        for (int i = 0; i < DemoData.COMPANIES.size(); i++) {
            var fields = DemoData.COMPANIES.get(i).split("[|]");
            String email = email("entreprise", i);
            var account = accounts.registerCompany(new AccountDtos.CompanyRegisterRequest(email, PASSWORD, fields[4],
                    fields[3], null, fields[0], fields[1], fields[2], fields[3] + " " + fields[4],
                    Set.of(track("IID"), track("GI"))));
            var actor = actor(account.entrepriseId(), fields[3], fields[4], email);
            if (i < 13) {
                for (var coordinator : coordinators) accounts.approveCompany(actor.id(), coordinator.user().getCompteId());
            } else if (i == 13) {
                for (var coordinator : coordinators) accounts.rejectCompany(actor.id(),
                        "Le justificatif d'immatriculation doit être renouvelé.", coordinator.user().getCompteId());
            }
            long tutor = conventions.createTutor(actor.user(), new ConventionDtos.TutorInput(fields[7], fields[6],
                    email("tuteur", i), fields[8])).id();
            companies.add(new Company(actor, fields[0], fields[2], fields[5], tutor));
        }
    }

    private void seedCohort(int track, LocalDate creation, boolean historical) throws IOException {
        int studentCount = historical ? 6 : 14;
        List<Opening> cohort = createOpenings(track, creation, historical);
        for (int i = 0; i < studentCount; i++) {
            at(creation);
            var student = student(track, i, historical);
            if (historical) {
                Opening primary = cohort.get(i < 2 ? 0 : 1 + (i - 2) % 3);
                apply(primary, student, track, i, creation.plusDays(2),
                        i < 4 ? Outcome.CONFIRM : i == 5 ? Outcome.REJECT : Outcome.REVIEW, historical);
                for (var other : cohort.subList(1, 4).stream().filter(offer -> offer != primary)
                        .limit(i < 3 ? 2 : 1).toList()) {
                    apply(other, student, track, i, creation.plusDays(3), Outcome.SUBMITTED, historical);
                }
            } else {
                if (i < 6) {
                    int primary = i < 2 ? 0 : i < 4 ? 1 : i == 4 && track == 0 ? 2 : 3;
                    LocalDate submission = primary < 2 ? creation.plusDays(1)
                            : primary == 2 ? REFERENCE.minusDays(34) : REFERENCE.minusDays(5);
                    apply(cohort.get(primary), student, track, i, submission, Outcome.CONFIRM, historical);
                }
                int extraCount = i == 6 ? 3 : 2;
                for (int k = 0; k < extraCount; k++) {
                    Outcome outcome = k != 0 ? Outcome.SUBMITTED : switch (i) {
                        case 6, 7 -> Outcome.REJECT;
                        case 8 -> Outcome.ACCEPT;
                        case 9 -> Outcome.FUTURE_INTERVIEW;
                        default -> Outcome.REVIEW;
                    };
                    apply(cohort.get(4 + (i + k) % 8), student, track, i,
                            REFERENCE.minusDays(5), outcome, historical);
                }
            }
        }
    }

    private List<Opening> createOpenings(int track, LocalDate creation, boolean historical) {
        List<Opening> cohort = new ArrayList<>();
        int count = historical ? 4 : 16;
        for (int i = 0; i < count; i++) {
            at(creation);
            int catalogIndex = (historical ? i : i + 4);
            var spec = (track == 0 ? DemoData.IID : DemoData.GI).get(catalogIndex % 10).split("[|]");
            String title = spec[0] + " - " + DemoData.CONTEXTS.get(catalogIndex / 5);
            Company company = companies.get((catalogIndex + 4 * track) % 13);
            InternshipType type = i == 0 ? InternshipType.PFE : historical || i % 3 == 0
                    ? InternshipType.STAGE_ETE : InternshipType.STAGE_INITIATION;
            LocalDate start = historical ? (i == 0 ? LocalDate.of(2026, 1, 12) : LocalDate.of(2026, 6, 1).plusDays(i))
                    : switch (i) {
                        case 0 -> LocalDate.of(2026, 9, 1);
                        case 1 -> LocalDate.of(2026, 10, 1);
                        case 2 -> LocalDate.of(2026, 12, 1);
                        default -> REFERENCE.plusDays(30 + i * 2L);
                    };
            int months = i == 0 ? 4 : i == 1 && !historical ? 1 : 2;
            LocalDate end = start.plusMonths(months);
            LocalDate deadline = i == 0 || historical || i == 1 ? creation.plusDays(5) : start.minusDays(4);
            var tracks = i != 0 && i % 4 == 2 ? Set.of(track("IID"), track("GI")) : Set.of(track(track == 0 ? "IID" : "GI"));
            var skillIds = Set.copyOf(skills(track));
            String description = company.description() + " Dans le cadre du projet « " + title + " », l'équipe "
                    + "prépare un livrable qui sera repris par le service opérationnel. Le stage comprend un cadrage, "
                    + "un prototype vérifié et une restitution aux utilisateurs métier. " + spec[1];
            var view = offers.create(company.actor().user(), new OfferDtos.Edit(title, description,
                    "Un point technique est prévu chaque semaine. Le livrable inclut une notice d'utilisation et les résultats de validation.",
                    type, months, start, end, deadline, "Site de " + company.city(), company.city(), 3 + i % 3,
                    year(historical), tracks, skillIds));
            if (historical || i != 12) offers.submit(view.id(), company.actor().user());
            if (historical || i != 12 && i != 13) {
                for (int target = 0; target < coordinators.size(); target++) {
                    if (tracks.contains(track(target == 0 ? "IID" : "GI"))) {
                        offers.decide(view.id(), coordinators.get(target).user(),
                                i == 14 ? "Les conditions de présence sur site doivent être précisées." : null);
                    }
                }
            }
            if (!historical && i == 15) offers.close(view.id(), company.actor().user());
            var opening = new Opening(view.id(), company, title, spec[1], type, start, end);
            cohort.add(opening);
            openings.add(opening);
        }
        return cohort;
    }

    private Actor student(int track, int index, boolean historical) throws IOException {
        int serial = 20 * track + (historical ? index : index + 6);
        var name = DemoData.STUDENTS.get(serial).split("[|]");
        String email = email("etudiant", serial);
        String trackName = track == 0 ? "IID" : "GI";
        String number = "ENSA-" + (historical ? "25" : "26") + "-" + trackName + "-" + String.format(Locale.ROOT, "%02d", index + 1);
        int level = index < 2 ? 5 : index >= 11 ? 3 : 4;
        var account = accounts.registerStudent(new AccountDtos.StudentRegisterRequest(email, PASSWORD, name[1], name[0],
                null, number, track(trackName), year(historical), level));
        accounts.decideStudent(account.id(), coordinators.get(track).id(), null);
        profiles.updateMyProfile(account.id(), new AccountDtos.UpdateProfileRequest(name[1], name[0], null,
                "https://portfolio.example.test/" + email.substring(0, email.indexOf('@')), skills(track),
                null, null, null, null, null));
        var actor = actor(account.id(), name[0], name[1], email);
        profiles.uploadMyCv(account.id(), cv(actor, track, number, level, index));
        return actor;
    }

    private void apply(Opening opening, Actor student, int track, int index, LocalDate submitted,
                       Outcome outcome, boolean historical) throws IOException {
        at(submitted);
        var attachment = cv(student, track, "Dossier de candidature", index < 2 ? 5 : index >= 11 ? 3 : 4, index);
        var letter = pdf("lettre-motivation.pdf", "Lettre de motivation", student.name(),
                "À l'attention de " + opening.company().name(),
                "Objet : candidature - " + opening.title(),
                "Je souhaite contribuer à un projet appliqué dans le cadre de mon cursus à l'ENSA Khouribga.",
                "Mes travaux universitaires m'ont appris à expliciter les choix techniques et à vérifier le résultat avec des jeux d'essai.",
                "Je souhaite discuter du périmètre, des contraintes d'exploitation et des critères de livraison lors d'un entretien.");
        var application = applications.submit(student.user(), new ApplicationDtos.Submission(opening.id(),
                "Je vous transmets mon dossier pour participer au projet « " + opening.title() + " »."), attachment, letter);
        if (outcome == Outcome.SUBMITTED) return;
        var company = opening.company().actor().user();
        at(submitted.plusDays(1));
        applications.review(application.id(), company);
        if (outcome == Outcome.REVIEW) return;
        LocalDate interview = outcome == Outcome.FUTURE_INTERVIEW ? REFERENCE.plusDays(4) : submitted.plusDays(2);
        var meeting = applications.interview(application.id(), company, new ApplicationDtos.InterviewRequest(
                moment(interview, 10 + index % 5), InterviewMode.PRESENTIEL, "Accueil - site de " + opening.company().city()));
        if (outcome == Outcome.FUTURE_INTERVIEW) return;
        at(interview.plusDays(1));
        applications.finishInterview(application.id(), company, meeting.entretien().revision(), InterviewStatus.REALISE);
        if (outcome == Outcome.REJECT) {
            applications.reject(application.id(), company,
                    "Le poste exige une disponibilité sur site incompatible avec le calendrier proposé.");
            return;
        }
        applications.accept(application.id(), company);
        if (outcome == Outcome.ACCEPT) return;
        applications.confirm(application.id(), student.user());
        prepareStage(opening, student, track, index, application.id(), historical);
    }

    private void prepareStage(Opening opening, Actor student, int track, int index, long application, boolean historical) throws IOException {
        long id = jdbc.queryForObject("select id from convention where candidature_id=?", Long.class, application);
        var coordinator = coordinators.get(track).user();
        var company = opening.company().actor().user();
        boolean paid = index % 3 != 2;
        var details = new ConventionDtos.Details(opening.title(), opening.missions(), opening.start(), opening.end(),
                paid, paid ? BigDecimal.valueOf(1800 + 300L * index) : null);
        conventions.update(id, company, new ConventionDtos.Edit(opening.company().tutor(), details));
        if (!historical && track == 1 && index == 5) return;
        conventions.submit(id, company);
        var approved = conventions.approve(id, coordinator);
        if (!historical && (index == 5 || track == 1 && index == 4)) return;
        var faculty = teachers.get(track);
        Actor supervisor = faculty.get(index % 5);
        conventions.assign(id, supervisor.id(), coordinator);
        conventions.uploadSigned(id, student.user(), pdf(approved.numero() + "-signee.pdf", "Convention signée",
                "Référence " + approved.numero(), student.name() + " | " + opening.company().name(),
                "Période : " + opening.start() + " au " + opening.end(), "Sujet : " + opening.title(),
                "Encadrement : " + supervisor.name(), "Paraphes simulés : étudiant, entreprise et coordination."));
        conventions.sign(id, coordinator);

        int[] reportDays = historical ? (index < 2 ? new int[] {12, 25, 41, 55} : new int[] {11, 24, 38})
                : switch (index) {
                    case 0, 1 -> new int[] {12, 26};
                    case 2 -> new int[] {13};
                    case 4 -> new int[] {4, 8};
                    default -> new int[] {};
                };
        for (int day : reportDays) {
            at(opening.start().plusDays(day));
            String summary = day <= 13 ? "Cadrage du périmètre et revue des contraintes avec le tuteur."
                    : "Prototype vérifié sur données synthétiques et revue des écarts avec l'équipe.";
            var report = supervision.upload(id, student.user(), new SupervisionDtos.ReportInput(
                    "Point d'avancement - jour " + day, summary), pdf("avancement-j" + day + ".pdf",
                    "Rapport d'avancement", student.name(), opening.title(), "Jour " + day + " — " + summary,
                    "Travaux en cours : " + opening.missions(),
                    "Prochaine étape : documenter les cas limites et préparer la revue du livrable."));
            if (day <= 26) supervision.comment(report.id(), supervisor.user(),
                    "Ajoutez les critères de validation et explicitez les écarts avant la prochaine revue.");
            if (day == 12) supervision.comment(report.id(), company,
                    "Le périmètre a été confirmé par l'équipe opérationnelle. Le prochain point portera sur les mesures.");
        }

        if (historical || index == 2 || index == 3) {
            at(opening.end().plusDays(1));
            Map<Long, BigDecimal> scores = new LinkedHashMap<>();
            for (var criterion : supervision.criteria(id, company)) {
                scores.put(criterion.id(), BigDecimal.valueOf(13 + (index + scores.size() + track) % 6));
            }
            supervision.evaluate(id, company, new SupervisionDtos.EvaluationInput(
                    "Démarche structurée et restitution précise. Les arbitrages sont documentés avec l'équipe.", scores));
        }
        if (opening.type() == InternshipType.PFE) {
            LocalDate deposited = historical ? opening.end().plusDays(2) : REFERENCE.minusDays(2);
            at(deposited);
            defenses.upload(id, student.user(), pdf("rapport-final.pdf", "Rapport final de PFE", student.name(),
                    opening.title(), "Résumé : le projet répond à un besoin de l'équipe de " + opening.company().city() + ".",
                    "Méthode : " + opening.missions(), "Résultats : le prototype couvre les cas prioritaires du scénario d'essai.",
                    "Limites : les volumes de production et les contraintes de reprise nécessitent une validation complémentaire."));
            LocalDate scheduled = historical ? opening.end().plusWeeks(2).plusDays(track * 2L + index)
                    : opening.end().plusDays(12 + track * 2L + index);
            var jury = List.of(supervisor, faculty.get(2), faculty.get(3));
            var defense = defenses.schedule(new DefenseDtos.Schedule(id, rooms.get(track * 2 + index),
                    moment(scheduled, 10), jury.stream().map(Actor::id).toList()), coordinator);
            if (historical) {
                at(scheduled);
                for (int member = 0; member < jury.size(); member++) {
                    defenses.grade(defense.id(), jury.get(member).user(), BigDecimal.valueOf(13 + member + index + track));
                }
                defenses.validate(defense.id(), coordinator);
            }
        }
        if (!historical && track == 0 && index == 4) {
            at(REFERENCE);
            supervision.remind(id);
        }
    }

    private Actor actor(long id, String first, String last, String email) {
        var user = (CustomUserDetails) context.getBean(CustomUserDetailsService.class).loadUserByUsername(email);
        var actor = new Actor(user, id, first + " " + last, email);
        participants.add(actor);
        return actor;
    }

    private long year(boolean historical) {
        return jdbc.queryForObject("select id from annee_universitaire where libelle=?", Long.class,
                historical ? "2025-2026" : "2026-2027");
    }

    private long track(String code) {
        return jdbc.queryForObject("select id from filiere where code=?", Long.class, code);
    }

    private List<Long> skills(int track) {
        return track == 0
                ? jdbc.queryForList("select id from competence where libelle in ('Python','Analyse de données','SQL / MySQL','Git') order by id", Long.class)
                : jdbc.queryForList("select id from competence where libelle in ('Java','Spring Boot','React','TypeScript','Docker','Git') order by id", Long.class);
    }

    private void at(LocalDate date) {
        clock.setClock(Clock.fixed(moment(date, 14), OfferService.MOROCCO));
    }

    private static Instant moment(LocalDate date, int hour) {
        return date.atTime(LocalTime.of(hour, 0)).atZone(OfferService.MOROCCO).toInstant();
    }

    private static String email(String role, int index) {
        return role + "." + String.format(Locale.ROOT, "%02d", index + 1) + DOMAIN;
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Variable requise : " + name);
        return value;
    }

    private static MultipartFile cv(Actor person, int track, String number, int level, int index) throws IOException {
        var topic = (track == 0 ? DemoData.IID : DemoData.GI).get(index % 10).split("[|]");
        return pdf("cv.pdf", person.name(), "Élève ingénieur | " + (track == 0 ? "Informatique et Ingénierie des Données" : "Génie Informatique"),
                person.email(), "FORMATION", "ENSA Khouribga - Cycle ingénieur - année " + level, number,
                "PROJET ACADÉMIQUE", topic[0], topic[1], "COMPÉTENCES",
                track == 0 ? "Python, analyse de données, SQL, Git" : "Java, Spring Boot, React, TypeScript, Docker, Git",
                "PORTFOLIO", "https://portfolio.example.test/" + person.email().split("@")[0],
                "LANGUES", "Arabe : langue maternelle | Français : courant | Anglais : technique");
    }

    private static MultipartFile pdf(String filename, String title, String... sections) throws IOException {
        try (var doc = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            doc.getDocumentInformation().setTitle(title);
            doc.getDocumentInformation().setAuthor("StageENSA");
            var page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            var normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            var bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            try (var content = new PDPageContentStream(doc, page)) {
                content.setNonStrokingColor(new java.awt.Color(18, 52, 67));
                content.addRect(0, 715, page.getMediaBox().getWidth(), 127);
                content.fill();
                content.setNonStrokingColor(java.awt.Color.WHITE);
                line(content, bold, 22, title, 770);
                line(content, normal, 10, "StageENSA  /  ENSA Khouribga", 743);
                content.setNonStrokingColor(new java.awt.Color(31, 52, 58));
                int y = 683;
                for (String section : sections) {
                    boolean heading = section.length() < 28 && section.equals(section.toUpperCase(Locale.FRENCH));
                    String pending = "";
                    for (String word : section.split(" ")) {
                        String candidate = pending.isEmpty() ? word : pending + " " + word;
                        if (normal.getStringWidth(candidate) * 0.011 > 487 && !pending.isEmpty()) {
                            line(content, normal, 11, pending, y);
                            y -= 16;
                            pending = word;
                        } else {
                            pending = candidate;
                        }
                    }
                    line(content, heading ? bold : normal, heading ? 10 : 11, pending, y);
                    y -= heading ? 20 : 24;
                }
                line(content, normal, 9, "Document fictif de démonstration - Sans valeur administrative", 58);
            }
            doc.save(bytes);
            return new PdfUpload(filename, bytes.toByteArray());
        }
    }

    private static void line(PDPageContentStream content, PDType1Font font, int size, String text, int y) throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(54, y);
        content.showText(text);
        content.endText();
    }

    private record PdfUpload(String filename, byte[] data) implements MultipartFile {
        public String getName() { return "file"; }
        public String getOriginalFilename() { return filename; }
        public String getContentType() { return "application/pdf"; }
        public boolean isEmpty() { return data.length == 0; }
        public long getSize() { return data.length; }
        public byte[] getBytes() { return data.clone(); }
        public InputStream getInputStream() { return new ByteArrayInputStream(data); }
        public void transferTo(File target) throws IOException { Files.write(target.toPath(), data); }
    }
}
