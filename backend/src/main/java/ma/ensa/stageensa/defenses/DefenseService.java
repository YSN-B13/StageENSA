package ma.ensa.stageensa.defenses;

import java.math.BigDecimal;
import java.net.URI;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import ma.ensa.stageensa.accounts.CompteRepository;
import ma.ensa.stageensa.accounts.CoordinateurRepository;
import ma.ensa.stageensa.accounts.EnseignantRepository;
import ma.ensa.stageensa.accounts.Role;
import ma.ensa.stageensa.audit.AuditService;
import ma.ensa.stageensa.common.*;
import ma.ensa.stageensa.conventions.ConventionAccess;
import ma.ensa.stageensa.conventions.ConventionService;
import ma.ensa.stageensa.notifications.NotificationService;
import ma.ensa.stageensa.offers.OfferService;
import ma.ensa.stageensa.parameters.ParametreService;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class DefenseService {
    private static final DateTimeFormatter MEETING_DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu 'à' HH:mm", Locale.FRENCH)
            .withZone(OfferService.MOROCCO);
    private final DefenseRepository repo;
    private final ConventionAccess conventions;
    private final ConventionService dossiers;
    private final EnseignantRepository teachers;
    private final CoordinateurRepository coordinators;
    private final CompteRepository accounts;
    private final ParametreService params;
    private final ClockProvider clock;
    private final TransactionalPdfStorage uploads;
    private final PdfStorageService storage;
    private final DefensePdf pdf;
    private final AuditService audit;
    private final NotificationService notifications;
    private final String publicUrl;

    DefenseService(DefenseRepository repo, ConventionAccess conventions, ConventionService dossiers,
            EnseignantRepository teachers, CoordinateurRepository coordinators, CompteRepository accounts,
            ParametreService params, ClockProvider clock, TransactionalPdfStorage uploads, PdfStorageService storage,
            DefensePdf pdf, AuditService audit, NotificationService notifications,
            @Value("${stageensa.public-url:}") String publicUrl) {
        this.repo = repo;
        this.conventions = conventions;
        this.dossiers = dossiers;
        this.teachers = teachers;
        this.coordinators = coordinators;
        this.accounts = accounts;
        this.params = params;
        this.clock = clock;
        this.uploads = uploads;
        this.storage = storage;
        this.pdf = pdf;
        this.audit = audit;
        this.notifications = notifications;
        this.publicUrl = publicUrl.strip().replaceFirst("/+$", "");
        if (!this.publicUrl.isEmpty()) {
            var uri = URI.create(this.publicUrl);
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) {
                throw new IllegalArgumentException("L’URL publique de StageENSA doit désigner la racine de l’application.");
            }
        }
    }

    @Transactional(readOnly = true)
    public DefenseDtos.Report report(Long convention, CustomUserDetails user) {
        var stored = repo.report(convention);
        Long defense = repo.defenseId(convention);
        checkReportAccess(convention, defense, user);
        return new DefenseDtos.Report(stored == null ? null : stored.name(), stored == null ? null : stored.deposited(), defense);
    }

    public DefenseDtos.Report upload(Long convention, CustomUserDetails user, MultipartFile file) {
        conventions.lock(convention, user, Role.ETUDIANT);
        requireMutable(repo.stage(convention));
        if (repo.report(convention) != null) throw conflict("Un rapport final a déjà été déposé.");
        long size = params.getLongValue("RAPPORT_FINAL_TAILLE_MAX_MO", 20);
        var path = uploads.store("rapports-finaux", file, size * 1024 * 1024);
        var now = clock.now();
        var name = file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()
                ? "rapport-final.pdf" : file.getOriginalFilename();
        repo.addReport(convention, user.getCompteId(), path, name, now);
        return new DefenseDtos.Report(name, now, null);
    }

    @Transactional(readOnly = true)
    public ConventionService.Download downloadReport(Long convention, CustomUserDetails user) {
        checkReportAccess(convention, repo.defenseId(convention), user);
        var report = repo.report(convention);
        if (report == null) throw DefenseRepository.missing("Rapport final indisponible.");
        return new ConventionService.Download(storage.loadPdf(report.path()), report.name());
    }

    public DefenseDtos.View schedule(DefenseDtos.Schedule input, CustomUserDetails user) {
        var convention = conventions.lock(input.conventionId(), user, Role.COORDINATEUR);
        var stage = repo.stage(input.conventionId());
        requireMutable(stage);
        if (repo.defenseId(stage.id()) != null) throw conflict("Une soutenance est déjà programmée pour ce stage.");
        if (repo.report(stage.id()) == null) throw conflict("Le rapport final doit être déposé avant la planification.");
        var start = input.dateHeureDebut();
        if (!start.isAfter(clock.now()) || !start.atZone(OfferService.MOROCCO).toLocalDate()
                .isAfter(dossiers.effective(convention).dateFin())) {
            throw new BadRequestException("DEFENSE_DATE", "Choisissez une date future après la fin du stage.");
        }
        var ids = input.juryIds();
        if (ids.size() != 3 || new HashSet<>(ids).size() != 3 || !ids.contains(stage.supervisor())) {
            throw new BadRequestException("DEFENSE_JURY", "Le jury doit inclure trois enseignants distincts, dont l’encadrant.");
        }
        var room = repo.room(input.salleId(), true);
        if (!room.available()) throw conflict("Cette salle est indisponible.");
        for (Long id : ids.stream().sorted().toList()) {
            teachers.findOneById(id).filter(t -> t.getCompte().isActif())
                    .orElseThrow(() -> new BadRequestException("DEFENSE_TEACHER", "Choisissez trois enseignants actifs."));
        }
        var end = start.plus(params.getLongValue("SOUTENANCE_DUREE_MINUTES", 45), ChronoUnit.MINUTES);
        if (repo.roomConflict(room.id(), start, end)
                || ids.stream().anyMatch(id -> repo.teacherConflict(id, start, end))) {
            throw conflict("La salle ou l’un des membres du jury est déjà occupé pendant ce créneau.");
        }
        repo.addDefense(stage.id(), room.id(), start, end, repo.juryWeight(), convention.getSeuilAdmission());
        Long id = repo.defenseId(stage.id());
        var functions = List.of("PRESIDENT", "RAPPORTEUR").iterator();
        for (Long teacher : ids) {
            repo.addJuror(id, teacher,
                    teacher.equals(stage.supervisor()) ? "ENCADRANT" : functions.next());
        }
        audit.record("SOUTENANCE", stage.id(), "SOUTENANCE_PLANIFIEE", null, user.getCompteId());
        String route = publicUrl.isEmpty() ? "#soutenances/" + id : publicUrl + "/#soutenances/" + id;
        String message = "Soutenance de %s le %s (heure du Maroc), salle %s — %s.\nDossier : %s"
                .formatted(stage.name(), MEETING_DATE.format(start), room.code(), room.building(), route);
        notifyParticipants(id, stage, "SOUTENANCE_PLANIFIEE", message, "1");
        return view(repo.defense(id, false), stage, user);
    }

    @Transactional(readOnly = true)
    public DefenseDtos.ListView list(CustomUserDetails user, int page, int limit) {
        var scope = switch (user.getRole()) {
            case ETUDIANT -> "s.compte_id=?";
            case ENSEIGNANT -> """
                    exists (select 1 from membre_jury j join enseignant e on e.id=j.enseignant_id
                    where j.soutenance_id=d.id and e.compte_id=?)
                    """;
            case COORDINATEUR -> "i.filiere_id=?";
            default -> throw forbidden();
        };
        var id = user.getRole() == Role.COORDINATEUR ? track(user) : user.getCompteId();
        var items = repo.ids(scope, id, limit + 1, (long) page * limit);
        return new DefenseDtos.ListView(items.stream().limit(limit).map(d -> detail(d, user)).toList(), items.size() > limit);
    }

    @Transactional(readOnly = true)
    public DefenseDtos.View detail(Long id, CustomUserDetails user) {
        var d = repo.defense(id, false);
        var stage = repo.stage(d.convention());
        check(d, stage, user);
        return view(d, stage, user);
    }

    public DefenseDtos.View grade(Long id, CustomUserDetails user, BigDecimal note) {
        if (user.getRole() != Role.ENSEIGNANT) throw forbidden();
        var d = repo.defense(id, true);
        var stage = repo.stage(d.convention());
        check(d, stage, user);
        requireMutable(stage);
        if (repo.result(id) != null) throw conflict("Les notes sont verrouillées par le procès-verbal validé.");
        if (clock.now().isBefore(d.end())) throw conflict("La saisie des notes s’ouvre à la fin de la soutenance.");
        DefensePolicy.validateNote(note);
        var juror = ownJuror(id, user);
        repo.grade(id, juror.teacher(), note, clock.now());
        return view(d, stage, user);
    }

    public DefenseDtos.View validate(Long id, CustomUserDetails user) {
        var d = repo.defense(id, true);
        var stage = repo.stage(d.convention());
        requireCoordinator(stage, user);
        requireMutable(stage);
        if (repo.result(id) == null) publish(d, stage, user, 1, null);
        return view(d, stage, user);
    }

    public DefenseDtos.View requestCorrection(Long id, CustomUserDetails user, DefenseDtos.CorrectionInput req) {
        var d = repo.defense(id, true);
        var stage = repo.stage(d.convention());
        check(d, stage, user);
        requireMutable(stage);
        var current = repo.result(id);
        if (current == null) throw conflict("Le procès-verbal n’est pas encore validé.");
        var member = switch (user.getRole()) {
            case ENSEIGNANT -> ownJuror(id, user);
            case COORDINATEUR -> repo.jury(id).stream().filter(j -> j.teacher().equals(req.enseignantId()))
                    .findFirst().orElseThrow(() -> new BadRequestException("DEFENSE_JURY", "Sélectionnez le juré concerné."));
            default -> throw forbidden();
        };
        if (req.enseignantId() != null && !member.teacher().equals(req.enseignantId())) throw forbidden();
        DefensePolicy.validateNote(req.nouvelleNoteProposee());
        if (member.note().compareTo(req.nouvelleNoteProposee()) == 0
                || repo.corrections(id).stream().anyMatch(c -> c.teacher().equals(member.teacher()) && "A_TRAITER".equals(c.status()))) {
            throw conflict("Cette note est inchangée ou fait déjà l’objet d’une demande en attente.");
        }
        Long correction = repo.addCorrection(id, member, user.getCompteId(), current, req, clock.now());
        audit.record("SOUTENANCE", stage.id(), "CORRECTION_NOTE_DEMANDEE", req.motif(), user.getCompteId());
        for (var coordinator : coordinators.findByFiliereIdAndCompteActifTrue(stage.track())) {
            var recipient = coordinator.getCompte();
            notifications.notifyUser(recipient.getId(), recipient.getEmail(), "CORRECTION_NOTE_DEMANDEE",
                    "Correction d'une note de soutenance", "Une demande de correction motivée est disponible.",
                    "CORRECTION_DEMANDEE_" + correction + "_" + recipient.getId());
        }
        return view(d, stage, user);
    }

    public DefenseDtos.View decideCorrection(Long id, Long request, CustomUserDetails user, String rejection) {
        var d = repo.defense(id, true);
        var stage = repo.stage(d.convention());
        requireCoordinator(stage, user);
        requireMutable(stage);
        var req = repo.corrections(id).stream().filter(c -> c.id().equals(request)).findFirst()
                .orElseThrow(() -> DefenseRepository.missing("Demande de correction introuvable."));
        if (!"A_TRAITER".equals(req.status())) throw conflict("La demande a déjà été traitée.");
        if (rejection == null) {
            repo.grade(id, req.teacher(), req.proposed(), clock.now());
            publish(d, stage, user, repo.result(id).version() + 1, req.reason());
        }
        var decision = rejection == null ? "APPROUVEE" : "REFUSEE";
        repo.decideCorrection(request, user.getCompteId(), decision, rejection, clock.now());
        audit.record("SOUTENANCE", stage.id(), "CORRECTION_NOTE_" + decision, rejection, user.getCompteId());
        var recipientId = repo.jury(id).stream().filter(j -> j.teacher().equals(req.teacher())).findFirst().orElseThrow().account();
        var recipient = accounts.findById(recipientId).orElseThrow();
        notifications.notifyUser(recipientId, recipient.getEmail(), "CORRECTION_NOTE_" + decision, "Décision sur la correction d’une note",
                rejection == null ? "Le procès-verbal révisé est disponible." : "La demande a été refusée. " + rejection,
                "CORRECTION_DECISION_" + request + "_" + recipientId);
        return view(d, stage, user);
    }

    @Transactional(readOnly = true)
    public ConventionService.Download downloadPv(Long id, int version, CustomUserDetails user) {
        var d = repo.defense(id, false);
        check(d, repo.stage(d.convention()), user);
        var bytes = repo.pv(id, version);
        return new ConventionService.Download(new ByteArrayResource(bytes), "PV-" + id + "-v" + version + ".pdf");
    }

    @Transactional(readOnly = true)
    public List<DefenseDtos.Room> rooms(CustomUserDetails user) {
        track(user);
        return repo.rooms().stream().map(DefenseService::room).toList();
    }

    public List<DefenseDtos.Room> saveRoom(Long id, DefenseDtos.RoomInput data, CustomUserDetails user) {
        track(user);
        repo.saveRoom(id, data);
        return rooms(user);
    }

    private void publish(DefenseRepository.Defense d, DefenseRepository.Stage stage, CustomUserDetails user,
            int version, String reason) {
        var jury = repo.jury(d.id());
        var tutor = repo.tutorNote(stage.id());
        if (jury.size() != 3 || jury.stream().anyMatch(j -> j.note() == null) || tutor == null) {
            throw conflict("Le procès-verbal exige les trois notes de jury et l’évaluation du tuteur.");
        }
        var thresholds = repo.gradeThresholds(d.convention(), d.threshold());
        var result = DefensePolicy.grade(jury.stream().map(DefenseRepository.Juror::note).toList(), tutor, d.weight(), thresholds);
        var bytes = pdf.generate(d, stage, repo.room(d.room(), false), jury, result, version, tutor);
        repo.addPv(d.id(), version, user.getCompteId(), clock.now(), result, tutor, bytes);
        audit.record("SOUTENANCE", stage.id(), version == 1 ? "PV_VALIDE" : "PV_REVISE", reason, user.getCompteId());
        notifyParticipants(d.id(), stage, "PV_DISPONIBLE", "Le procès-verbal de soutenance est disponible.", Integer.toString(version));
    }

    private void notifyParticipants(Long id, DefenseRepository.Stage stage, String type, String message, String suffix) {
        var recipients = new ArrayList<>(repo.jury(id).stream().map(DefenseRepository.Juror::account).toList());
        recipients.add(stage.student());
        for (Long account : recipients) {
            var recipient = accounts.findById(account).orElseThrow();
            notifications.notifyUser(account, recipient.getEmail(), type, "Soutenance PFE", message,
                    type + "_" + id + "_" + suffix + "_" + account);
        }
    }

    private DefenseDtos.View view(DefenseRepository.Defense d, DefenseRepository.Stage stage, CustomUserDetails user) {
        var jury = repo.jury(d.id()).stream().map(j -> {
            boolean mine = j.account().equals(user.getCompteId());
            return new DefenseDtos.Juror(j.teacher(), j.name(), j.role(),
                    mine || user.getRole() == Role.COORDINATEUR ? j.note() : null, mine);
        }).toList();
        var result = repo.result(d.id());
        var corrections = user.getRole() == Role.ETUDIANT ? List.<DefenseDtos.Correction>of() : repo.corrections(d.id()).stream()
                .filter(c -> user.getRole() == Role.COORDINATEUR
                        || jury.stream().anyMatch(j -> j.moi() && j.enseignantId().equals(c.teacher())))
                .map(c -> new DefenseDtos.Correction(c.id(), c.teacher(), c.version(), c.previous(), c.proposed(),
                        c.reason(), c.status(), c.decision())).toList();
        return new DefenseDtos.View(d.id(), stage.id(), stage.name(), room(repo.room(d.room(), false)), d.start(), d.end(),
                stage.archived(), jury, result == null ? null : new DefenseDtos.Result(result.version(), result.juryAverage(),
                        result.tutorNote(), result.grade(), result.admitted(), result.mention()), corrections);
    }

    private void checkReportAccess(Long convention, Long defense, CustomUserDetails user) {
        var stage = repo.stage(convention);
        if (defense == null) {
            conventions.read(convention, user);
            if (user.getRole() == Role.ENTREPRISE) throw forbidden();
        } else check(repo.defense(defense, false), stage, user);
    }

    private void check(DefenseRepository.Defense d, DefenseRepository.Stage stage, CustomUserDetails user) {
        switch (user.getRole()) {
            case COORDINATEUR -> requireCoordinator(stage, user);
            case ETUDIANT -> { if (!stage.student().equals(user.getCompteId())) throw forbidden(); }
            case ENSEIGNANT -> ownJuror(d.id(), user);
            default -> throw forbidden();
        }
    }

    private DefenseRepository.Juror ownJuror(Long id, CustomUserDetails user) {
        return repo.jury(id).stream().filter(j -> j.account().equals(user.getCompteId())).findFirst().orElseThrow(DefenseService::forbidden);
    }

    private Long track(CustomUserDetails user) {
        if (user.getRole() != Role.COORDINATEUR) throw forbidden();
        return coordinators.findByCompteId(user.getCompteId()).orElseThrow(DefenseService::forbidden).getFiliere().getId();
    }

    private void requireCoordinator(DefenseRepository.Stage stage, CustomUserDetails user) {
        if (!stage.track().equals(track(user))) throw forbidden();
    }

    private void requireMutable(DefenseRepository.Stage stage) {
        if (repo.archived(stage.year())) throw conflict("L’année universitaire est archivée.");
    }

    private static DefenseDtos.Room room(DefenseRepository.Room r) {
        return new DefenseDtos.Room(r.id(), r.code(), r.building(), r.capacity(), r.available());
    }

    private static ForbiddenException forbidden() { return new ForbiddenException("DEFENSE_SCOPE", "Accès à la soutenance refusé."); }
    private static ConflictException conflict(String text) { return new ConflictException("DEFENSE_CONFLICT", text); }
}
