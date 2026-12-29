package ma.ensa.stageensa.supervision;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import ma.ensa.stageensa.accounts.Role;
import ma.ensa.stageensa.common.*;
import ma.ensa.stageensa.conventions.*;
import ma.ensa.stageensa.notifications.NotificationOutboxRepository;
import ma.ensa.stageensa.notifications.NotificationService;
import ma.ensa.stageensa.offers.InternshipType;
import ma.ensa.stageensa.offers.OfferService;
import ma.ensa.stageensa.parameters.ParametreService;
import ma.ensa.stageensa.referentials.ReferentialService;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class SupervisionService {
    private final SupervisionRepository repository;
    private final DraftConventionRepository conventions;
    private final ConventionAccess access;
    private final ConventionService dossiers;
    private final TransactionalPdfStorage uploads;
    private final PdfStorageService storage;
    private final ParametreService parameters;
    private final ReferentialService referentials;
    private final NotificationService notifications;
    private final NotificationOutboxRepository outbox;
    private final ClockProvider clock;

    SupervisionService(SupervisionRepository repository, DraftConventionRepository conventions, ConventionAccess access,
            ConventionService dossiers, TransactionalPdfStorage uploads, PdfStorageService storage,
            ParametreService parameters, ReferentialService referentials, NotificationService notifications,
            NotificationOutboxRepository outbox, ClockProvider clock) {
        this.repository = repository;
        this.conventions = conventions;
        this.access = access;
        this.dossiers = dossiers;
        this.uploads = uploads;
        this.storage = storage;
        this.parameters = parameters;
        this.referentials = referentials;
        this.notifications = notifications;
        this.outbox = outbox;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SupervisionDtos.Followup followup(Long id, CustomUserDetails user) {
        var c = access.read(id, user);
        c.require(ConventionStatus.SIGNEE);
        var reports = repository.reports(id);
        var details = dossiers.effective(c);
        var due = deadline(c, details, reports);
        return new SupervisionDtos.Followup(due, details.dateFin().plusDays(c.getDelaiRapports()),
                due != null && today().isAfter(due), reports.stream().map(this::report).toList(),
                repository.evaluation(id).orElse(null));
    }

    @Transactional(readOnly = true)
    public LocalDate nextReportDeadline(Long id, CustomUserDetails user) {
        var convention = access.read(id, user);
        convention.require(ConventionStatus.SIGNEE);
        return deadline(convention, dossiers.effective(convention), repository.lastReportAt(id));
    }

    public SupervisionDtos.Report upload(Long id, CustomUserDetails user, SupervisionDtos.ReportInput data, MultipartFile file) {
        var c = access.lock(id, user, Role.ETUDIANT);
        c.require(ConventionStatus.SIGNEE);
        var dates = dossiers.effective(c);
        ProgressPolicy.submission(today(), dates.dateDebut(), dates.dateFin(), c.getDelaiRapports());
        var path = uploads.store("rapports-avancement", file,
                parameters.getLongValue("RAPPORT_AVANCEMENT_TAILLE_MAX_MO", 10) * 1024 * 1024);
        String name = file.getOriginalFilename();
        long reportId = repository.addReport(id, data, path, name == null || name.isBlank() ? "rapport.pdf" : name, clock.now());
        return report(findReport(reportId));
    }

    @Transactional(readOnly = true)
    public ConventionService.Download download(Long reportId, CustomUserDetails user) {
        var report = findReport(reportId);
        access.read(report.conventionId(), user).require(ConventionStatus.SIGNEE);
        return new ConventionService.Download(storage.loadPdf(report.path()), report.name());
    }

    public SupervisionDtos.Report comment(Long reportId, CustomUserDetails user, String text) {
        if (user.getRole() != Role.ENSEIGNANT && user.getRole() != Role.ENTREPRISE) throw ConventionAccess.forbidden();
        var report = findReport(reportId);
        var c = access.lock(report.conventionId(), user);
        c.require(ConventionStatus.SIGNEE);
        Long tutor = user.getRole() == Role.ENTREPRISE ? c.getTuteur().getId() : null;
        repository.addComment(reportId, user.getCompteId(), user.getRole().name(), tutor, text, clock.now());
        return report(report);
    }

    @Transactional(readOnly = true)
    public List<SupervisionDtos.Criteria> criteria(Long id, CustomUserDetails user) {
        if (user.getRole() != Role.ENTREPRISE) throw ConventionAccess.forbidden();
        access.read(id, user).require(ConventionStatus.SIGNEE);
        return repository.activeCriteria();
    }

    @Transactional(readOnly = true)
    public List<SupervisionDtos.Criteria> criteriaForCoordinator(CustomUserDetails user) {
        if (user.getRole() != Role.COORDINATEUR) throw ConventionAccess.forbidden();
        return repository.activeCriteria();
    }

    public SupervisionDtos.Criteria administer(Long id, CustomUserDetails user, SupervisionDtos.CriterionInput request) {
        if (user.getRole() != Role.COORDINATEUR) throw ConventionAccess.forbidden();
        if (id == null) id = repository.addCriterion(request);
        else if (!repository.setCriterion(id, request)) throw new ResourceNotFoundException("CRITERE_ABSENT", "Critère introuvable.");
        return new SupervisionDtos.Criteria(id, request.libelle().strip());
    }

    public SupervisionDtos.Evaluation evaluate(Long id, CustomUserDetails user, SupervisionDtos.EvaluationInput request) {
        var c = access.lock(id, user, Role.ENTREPRISE);
        c.require(ConventionStatus.SIGNEE);
        if (!today().isAfter(dossiers.effective(c).dateFin())) {
            throw new ConflictException("EVALUATION_PREMATUREE", "L’évaluation est ouverte après la fin du stage.");
        }
        if (repository.evaluation(id).isPresent()) {
            throw new ConflictException("EVALUATION_EXISTANTE", "Ce stage a déjà été évalué.");
        }
        var criteria = repository.activeCriteria();
        var ids = criteria.stream().map(SupervisionDtos.Criteria::id).collect(java.util.stream.Collectors.toSet());
        if (!ids.equals(request.notes().keySet())) {
            throw new BadRequestException("EVALUATION_GRILLE", "Une note est requise pour chaque critère de la grille active.");
        }
        var average = EvaluationPolicy.average(request.notes().values());
        boolean nonPfe = c.getApplication().getOffer().getTypeOffre() != InternshipType.PFE;
        var thresholds = c.getGradeThresholds();
        repository.evaluate(id, user.getCompteId(), c.getTuteur().getId(), request.appreciation().strip(), average,
                nonPfe ? average : null, nonPfe ? average.compareTo(thresholds.admission()) >= 0 : null,
                nonPfe ? EvaluationPolicy.mention(average, thresholds) : null, clock.now(), criteria, request.notes());
        var student = c.getApplication().getEnrollment().getEtudiant().getCompte();
        notifications.notifyUser(student.getId(), student.getEmail(), "EVALUATION_TUTEUR", "Évaluation disponible",
                "Le tuteur a enregistré son évaluation finale.", "EVALUATION_TUTEUR_" + id);
        return repository.evaluation(id).orElseThrow();
    }

    public void remind(Long id) {
        var c = conventions.findOneById(id).orElse(null);
        if (c == null || c.getStatut() != ConventionStatus.SIGNEE
                || !referentials.lockAndCheckYearMutable(c.getApplication().getEnrollment().getAnneeUniversitaire())) return;
        var details = dossiers.effective(c);
        var reports = repository.reports(id);
        var due = deadline(c, details, reports);
        if (due == null || !today().isAfter(due) || today().isAfter(details.dateFin().plusDays(c.getDelaiRapports()))) return;
        for (var account : List.of(c.getApplication().getEnrollment().getEtudiant().getCompte(),
                c.getEncadrant().getCompte())) {
            String key = "RAPPORT_RETARD_" + id + "_" + due + "_" + account.getId();
            if (!outbox.existsByDedupKey(key)) {
                notifications.notifyUser(account.getId(), account.getEmail(), "RAPPORT_RETARD", "Rapport d’avancement en retard",
                        "L’échéance du " + due + " est dépassée.", key);
            }
        }
    }

    private LocalDate deadline(DraftConvention c, ConventionDtos.Details details,
            List<SupervisionRepository.ReportRow> reports) {
        return deadline(c, details, reports.isEmpty() ? null : reports.getFirst().deposited());
    }

    private LocalDate deadline(DraftConvention c, ConventionDtos.Details details, Instant lastReport) {
        LocalDate last = lastReport == null ? null : LocalDate.ofInstant(lastReport, OfferService.MOROCCO);
        return ProgressPolicy.nextDeadline(details.dateDebut(), details.dateFin(), last, c.getPeriodiciteRapports());
    }

    private SupervisionRepository.ReportRow findReport(Long id) {
        return repository.report(id).orElseThrow(() -> new ResourceNotFoundException("RAPPORT_ABSENT", "Rapport introuvable."));
    }

    private SupervisionDtos.Report report(SupervisionRepository.ReportRow row) {
        return new SupervisionDtos.Report(row.id(), row.title(), row.summary(), row.name(), row.deposited(),
                repository.comments(row.id()));
    }

    private LocalDate today() { return LocalDate.ofInstant(clock.now(), OfferService.MOROCCO); }
}
