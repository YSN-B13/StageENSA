package ma.ensa.stageensa.applications;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.stream.Collectors;
import ma.ensa.stageensa.accounts.*;
import ma.ensa.stageensa.audit.AuditService;
import ma.ensa.stageensa.common.*;
import ma.ensa.stageensa.conventions.DraftConvention;
import ma.ensa.stageensa.conventions.DraftConventionRepository;
import ma.ensa.stageensa.notifications.NotificationService;
import ma.ensa.stageensa.offers.*;
import ma.ensa.stageensa.parameters.ParametreService;
import ma.ensa.stageensa.referentials.ReferentialService;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class ApplicationService {
    private final ApplicationRepository applications;
    private final OfferRepository offers;
    private final EtudiantRepository students;
    private final InscriptionUniversitaireRepository enrollments;
    private final CoordinateurRepository coordinators;
    private final InterviewRepository interviews;
    private final InterviewHistoryRepository interviewHistory;
    private final DraftConventionRepository conventions;
    private final ApplicationDocuments documents;
    private final ParametreService parameters;
    private final ReferentialService referentials;
    private final NotificationService notifications;
    private final AuditService audit;
    private final ClockProvider clock;
    private final PublicationDecisions publications;

    ApplicationService(ApplicationRepository applications, OfferRepository offers, EtudiantRepository students,
            InscriptionUniversitaireRepository enrollments, CoordinateurRepository coordinators,
            InterviewRepository interviews, InterviewHistoryRepository interviewHistory, DraftConventionRepository conventions,
            ApplicationDocuments documents, ParametreService parameters, ReferentialService referentials,
            NotificationService notifications, AuditService audit, ClockProvider clock, PublicationDecisions publications) {
        this.applications = applications;
        this.offers = offers;
        this.students = students;
        this.enrollments = enrollments;
        this.coordinators = coordinators;
        this.interviews = interviews;
        this.interviewHistory = interviewHistory;
        this.conventions = conventions;
        this.documents = documents;
        this.parameters = parameters;
        this.referentials = referentials;
        this.notifications = notifications;
        this.audit = audit;
        this.clock = clock;
        this.publications = publications;
    }

    public ApplicationDtos.View submit(CustomUserDetails user, ApplicationDtos.Submission data,
            MultipartFile cv, MultipartFile letter) {
        requireRole(user, Role.ETUDIANT);
        var student = lockStudent(user.getCompteId());
        if (student.getStatutValidation() != Etudiant.Validation.VALIDE) {
            throw new ForbiddenException("STUDENT_VALIDATION_REQUIRED", "Votre dossier étudiant doit être validé.");
        }
        var offer = lockOffer(data.offreId());
        referentials.assertYearMutable(offer.getAnneeUniversitaire());
        var enrollment = enrollments.findByEtudiantCompteIdAndAnneeUniversitaireId(user.getCompteId(),
                        offer.getAnneeUniversitaire().getId())
                .orElseThrow(ApplicationService::notEligible);
        if (!publications.approved(offer, enrollment.getFiliere().getId())
                || (offer.getTypeOffre() == InternshipType.PFE && !enrollment.isEstDerniereAnnee())) {
            throw notEligible();
        }
        if (!offer.openToApplicants(today())) {
            throw new ConflictException("APPLICATION_OFFER_CLOSED", "Cette offre n’accepte plus de candidatures.");
        }
        if (applications.existsByEtudiantIdAndOfferId(student.getId(), offer.getId())) {
            throw new ConflictException("APPLICATION_DUPLICATE", "Vous avez déjà candidaté à cette offre.");
        }
        if (applications.countByEtudiantIdAndStatutIn(student.getId(), ApplicationStatus.ACTIVE)
                >= parameters.getLongValue("CANDIDATURES_ACTIVES_MAX", 5)) {
            throw new ConflictException("APPLICATION_LIMIT", "Le plafond de candidatures actives est atteint.");
        }
        var application = applications.save(new Application(enrollment, offer, documents.store(cv, true),
                documents.store(letter, false), data.message() == null ? null : data.message().strip(), clock.now()));
        notifyCompany(application, "CANDIDATURE_SOUMISE", "Nouvelle candidature",
                "Une candidature a été déposée pour « " + offer.getTitre() + " ».");
        return view(application, user);
    }

    @Transactional(readOnly = true)
    public Page<ApplicationDtos.View> list(CustomUserDetails user, ApplicationStatus status, Long offerId, Pageable page) {
        var scope = scope(user);
        var result = applications.scopedList(scope.student(), scope.company(), scope.track(), status, offerId,
                PageRequest.of(page.getPageNumber(), Math.min(50, page.getPageSize())));
        if (result.isEmpty()) return result.map(a -> view(a, user));
        var ids = result.getContent().stream().map(Application::getId).toList();
        var interviewsByApplication = interviews.findByApplicationIdIn(ids).stream()
                .collect(Collectors.toMap(Interview::applicationId, Interview::view));
        var conventionsByApplication = conventions.applicationReferences(ids).stream()
                .collect(Collectors.toMap(DraftConventionRepository.ApplicationReference::getApplicationId,
                        DraftConventionRepository.ApplicationReference::getConventionId));
        var now = clock.now();
        return result.map(a -> view(a, interviewsByApplication.get(a.getId()),
                conventionsByApplication.get(a.getId()), now));
    }

    @Transactional(readOnly = true)
    public ApplicationDtos.View detail(Long id, CustomUserDetails user) {
        return view(readable(id, user), user);
    }

    @Transactional(readOnly = true)
    public Download download(Long id, CustomUserDetails user, boolean cv) {
        var application = readable(id, user);
        return cv ? new Download(documents.load(application.getCvPath()), application.getCvNom())
                : new Download(documents.load(application.getLettrePath()), application.getLettreNom());
    }

    public record Download(Resource resource, String name) {}

    public ApplicationDtos.View review(Long id, CustomUserDetails user) {
        var application = lockCompanyApplication(id, user);
        application.review(clock.now());
        notifyStudent(application, "CANDIDATURE_EN_EXAMEN", "Candidature en examen", "L’entreprise examine votre candidature.");
        return view(application, user);
    }

    public ApplicationDtos.View interview(Long id, CustomUserDetails user, ApplicationDtos.InterviewRequest request) {
        var application = lockCompanyApplication(id, user);
        Instant now = clock.now();
        validateSchedule(request, now);
        application.interview(now);
        var meeting = interviews.save(new Interview(application, request, now));
        recordInterview(application, meeting, "PLANIFIE", "Entretien planifié", user, now);
        return view(application, user);
    }

    public ApplicationDtos.View rescheduleInterview(Long id, CustomUserDetails user, ApplicationDtos.InterviewChange request) {
        var application = lockCompanyApplication(id, user);
        application.require(ApplicationStatus.ENTRETIEN);
        var meeting = requireInterview(id);
        var now = clock.now();
        validateSchedule(request.schedule(), now);
        meeting.reschedule(request, now);
        recordInterview(application, meeting, "REPLANIFIE", "Entretien replanifié", user, now);
        return view(application, user);
    }

    public ApplicationDtos.View finishInterview(Long id, CustomUserDetails user, int revision, InterviewStatus status) {
        var title = switch (status) {
            case ANNULE -> "Entretien annulé";
            case REALISE -> "Entretien réalisé";
            case ABSENT -> "Absence constatée à l’entretien";
            case PLANIFIE -> throw new BadRequestException("INTERVIEW_ACTION", "Utilisez la replanification.");
        };
        var application = lockCompanyApplication(id, user);
        application.require(ApplicationStatus.ENTRETIEN);
        var meeting = requireInterview(id);
        var now = clock.now();
        meeting.finish(status, revision, now);
        recordInterview(application, meeting, status.name(), title, user, now);
        return view(application, user);
    }

    @Transactional(readOnly = true)
    public List<ApplicationDtos.InterviewHistoryView> interviewHistory(Long id, CustomUserDetails user) {
        readable(id, user);
        return interviewHistory.findByInterviewApplicationIdOrderByRevision(id).stream().map(InterviewHistory::view).toList();
    }

    private Interview requireInterview(Long id) {
        return interviews.findByApplicationId(id).orElseThrow(() ->
                new ConflictException("INTERVIEW_REQUIRED", "Un entretien doit être programmé."));
    }

    private void recordInterview(Application application, Interview meeting, String action, String title,
            CustomUserDetails user, Instant now) {
        interviewHistory.save(new InterviewHistory(meeting, action, user.getCompteId(), now));
        var data = meeting.view();
        var date = DateTimeFormatter.ofPattern("dd/MM/uuuu à HH:mm", Locale.FRENCH)
                .withZone(OfferService.MOROCCO).format(data.dateHeure());
        var recipient = application.getEnrollment().getEtudiant().getCompte();
        var event = "ENTRETIEN_" + action;
        notifications.notifyUser(recipient.getId(), recipient.getEmail(), event, title,
                "Rendez-vous du " + date + " (heure du Maroc). Consultez la candidature n° " + application.getId()
                        + " pour les modalités.",
                event + "_" + application.getId() + "_" + data.revision() + "_" + recipient.getId());
    }

    private static void validateSchedule(ApplicationDtos.InterviewRequest request, Instant now) {
        if (!request.dateHeure().isAfter(now)) {
            throw new BadRequestException("INTERVIEW_DATE", "L’entretien doit être prévu dans le futur.");
        }
        if (request.modalite() == InterviewMode.VISIO) {
            validateInterviewLink(request.lieuOuLien().strip());
        }
    }

    public ApplicationDtos.View accept(Long id, CustomUserDetails user) {
        var application = lockCompanyApplication(id, user);
        var offer = application.getOffer();
        application.require(ApplicationStatus.ENTRETIEN);
        if (requireInterview(id).view().statut() != InterviewStatus.REALISE) {
            throw new ConflictException("INTERVIEW_NOT_COMPLETED", "Un entretien réalisé est nécessaire pour accepter la candidature.");
        }
        var now = clock.now();
        if (applications.reserved(offer.getId(), now) >= offer.getNbPlaces()) {
            throw new ConflictException("APPLICATION_CAPACITY", "Toutes les places de cette offre sont réservées.");
        }
        if (alreadyConfirmed(application)) {
            throw new ConflictException("APPLICATION_ALREADY_CONFIRMED", "Un stage de ce type est déjà confirmé pour cette année.");
        }
        long days = parameters.getLongValue("CONFIRMATION_DELAI_JOURS", 7);
        Instant deadline = now.atZone(OfferService.MOROCCO).plusDays(days).toInstant();
        application.accept(now, deadline);
        audit.record("CANDIDATURE", id, "CANDIDATURE_ACCEPTEE", null, user.getCompteId());
        notifyStudent(application, "CANDIDATURE_ACCEPTEE", "Candidature acceptée",
                "Votre candidature a été acceptée. Retrouvez l’échéance de confirmation dans votre espace.");
        return view(application, user);
    }

    public ApplicationDtos.View reject(Long id, CustomUserDetails user, String reason) {
        var application = lockCompanyApplication(id, user);
        application.require(ApplicationStatus.ENTRETIEN);
        var status = requireInterview(id).view().statut();
        if (status != InterviewStatus.REALISE && status != InterviewStatus.ABSENT) {
            throw new ConflictException("INTERVIEW_NOT_ASSESSED", "Confirmez la réalisation de l’entretien ou constatez l’absence.");
        }
        application.reject(reason, clock.now());
        audit.record("CANDIDATURE", id, "CANDIDATURE_REFUSEE", reason, user.getCompteId());
        notifyStudent(application, "CANDIDATURE_REFUSEE", "Candidature refusée", "Motif : " + reason);
        return view(application, user);
    }

    public ApplicationDtos.View withdraw(Long id, CustomUserDetails user) {
        var target = studentTarget(id, user);
        lockStudent(target.getStudentAccount());
        lockOffer(target.getOfferId());
        var application = get(id);
        requireMutable(application);
        application.withdraw(clock.now());
        notifyCompany(application, "CANDIDATURE_RETIREE", "Candidature retirée",
                "Une candidature à « " + application.getOffer().getTitre() + " » a été retirée.");
        return view(application, user);
    }

    public ApplicationDtos.View confirm(Long id, CustomUserDetails user) {
        var target = studentTarget(id, user);
        lockStudent(target.getStudentAccount());

        // Le verrou étudiant précède toujours les verrous d’offre, dans l’ordre croissant des IDs.
        var offerIds = new TreeSet<>(applications.acceptedOfferIds(target.getEtudiantId(), target.getYearId(),
                target.getType()));
        offerIds.add(target.getOfferId());
        for (Long offerId : offerIds) lockOffer(offerId);

        var application = get(id);
        if (application.getStatut() == ApplicationStatus.CONFIRMEE) return view(application, user);
        requireMutable(application);
        application.require(ApplicationStatus.ACCEPTEE);
        if (alreadyConfirmed(application)) {
            throw new ConflictException("APPLICATION_ALREADY_CONFIRMED", "Un stage de ce type est déjà confirmé pour cette année.");
        }
        Instant now = clock.now();
        var otherAcceptances = applications.findByEtudiantIdAndAnneeUniversitaireIdAndTypeOffreAndStatutOrderById(
                target.getEtudiantId(), target.getYearId(), target.getType(), ApplicationStatus.ACCEPTEE);
        application.confirm(now);
        for (Application other : otherAcceptances) {
            if (other.getId().equals(id)) continue;
            if (other.expire(now)) {
                notifyExpiration(other);
            } else {
                other.cancel(now);
                String event = "CANDIDATURE_ANNULEE";
                notifyCompany(other, event, "Réservation libérée", "L’étudiant a confirmé une autre offre du même type.");
                notifyStudent(other, event, "Acceptation annulée", "Votre autre acceptation a été annulée.");
            }
        }
        conventions.saveAndFlush(new DraftConvention(application, now));
        var offer = application.getOffer();
        if (applications.confirmed(offer.getId()) >= offer.getNbPlaces() && offer.close(now)) {
            notifyCompany(application, "OFFRE_COMPLETE", "Offre clôturée", "Toutes les places sont confirmées.");
        }
        audit.record("CANDIDATURE", id, "CANDIDATURE_CONFIRMEE", null, user.getCompteId());
        notifyCompany(application, "CANDIDATURE_CONFIRMEE", "Candidature confirmée", "L’étudiant a confirmé son stage.");
        notifyStudent(application, "CANDIDATURE_CONFIRMEE", "Stage confirmé", "Votre convention brouillon a été créée.");
        return view(application, user);
    }

    public void expire(Long id) {
        var target = applications.target(id).orElse(null);
        if (target == null) return;
        lockStudent(target.getStudentAccount());
        lockOffer(target.getOfferId());
        var application = get(id);
        if (referentials.lockAndCheckYearMutable(application.getOffer().getAnneeUniversitaire())
                && application.expire(clock.now())) {
            notifyExpiration(application);
        }
    }

    private Application lockCompanyApplication(Long id, CustomUserDetails user) {
        requireRole(user, Role.ENTREPRISE);
        var target = applications.target(id).orElseThrow(ApplicationService::notFound);
        if (!target.getCompanyAccount().equals(user.getCompteId())) throw outsideScope();
        lockStudent(target.getStudentAccount());
        lockOffer(target.getOfferId());
        var application = get(id);
        requireMutable(application);
        return application;
    }

    private ApplicationRepository.Target studentTarget(Long id, CustomUserDetails user) {
        requireRole(user, Role.ETUDIANT);
        var target = applications.target(id).orElseThrow(ApplicationService::notFound);
        if (!target.getStudentAccount().equals(user.getCompteId())) throw outsideScope();
        return target;
    }

    private boolean alreadyConfirmed(Application a) {
        return applications.existsByEtudiantIdAndAnneeUniversitaireIdAndTypeOffreAndStatut(
                a.getEtudiantId(), a.getAnneeUniversitaireId(), a.getTypeOffre(), ApplicationStatus.CONFIRMEE);
    }

    private Application readable(Long id, CustomUserDetails user) {
        Scope scope = scope(user);
        Application a = get(id);
        if ((scope.student() != null && !a.getEnrollment().getEtudiant().getCompte().getId().equals(scope.student()))
                || (scope.company() != null && !a.getOffer().getEntreprise().getCompte().getId().equals(scope.company()))
                || (scope.track() != null && !a.getEnrollment().getFiliere().getId().equals(scope.track()))) {
            throw outsideScope();
        }
        return a;
    }

    private record Scope(Long student, Long company, Long track) {}

    private Scope scope(CustomUserDetails user) {
        return switch (user.getRole()) {
            case ETUDIANT -> new Scope(user.getCompteId(), null, null);
            case ENTREPRISE -> new Scope(null, user.getCompteId(), null);
            case COORDINATEUR -> new Scope(null, null, coordinators.findByCompteId(user.getCompteId())
                    .orElseThrow(ApplicationService::outsideScope).getFiliere().getId());
            case ENSEIGNANT -> throw outsideScope();
        };
    }

    private ApplicationDtos.View view(Application a, CustomUserDetails user) {
        var interview = interviews.findByApplicationId(a.getId()).map(Interview::view).orElse(null);
        Long conventionId = a.getStatut() == ApplicationStatus.CONFIRMEE
                ? conventions.findByApplicationId(a.getId()).map(DraftConvention::getId).orElse(null) : null;
        return view(a, interview, conventionId, clock.now());
    }

    private ApplicationDtos.View view(Application a, ApplicationDtos.InterviewView interview, Long conventionId, Instant now) {
        var offer = a.getOffer();
        var history = a.getEnrollment();
        var student = history.getEtudiant().getCompte();
        return new ApplicationDtos.View(a.getId(), offer.getId(), offer.getTitre(), offer.getEntreprise().getRaisonSociale(),
                a.getTypeOffre(), student.getPrenom() + " " + student.getNom(), history.getFiliere().getLibelle(),
                history.getAnneeUniversitaire().getLibelle(), a.getStatut(), a.getMessage(), a.getMotifRefus(),
                a.getCvNom(), a.getLettreNom(), interview, a.getCreatedAt(), a.getAcceptedAt(),
                a.getConfirmationDeadline(), a.getConfirmedAt(), a.isExpired(now),
                offer.getAnneeUniversitaire().isCloturee(), a.getStatut() == ApplicationStatus.CONFIRMEE ? conventionId : null);
    }

    private void notifyExpiration(Application a) {
        String event = "ACCEPTATION_EXPIREE";
        notifyCompany(a, event, "Réservation expirée", "Une réservation est arrivée à échéance.");
        notifyStudent(a, event, "Acceptation expirée", "Le délai de confirmation de votre candidature est écoulé.");
    }

    private void notifyStudent(Application a, String event, String title, String message) {
        notify(a, a.getEnrollment().getEtudiant().getCompte(), event, title, message);
    }

    private void notifyCompany(Application a, String event, String title, String message) {
        notify(a, a.getOffer().getEntreprise().getCompte(), event, title, message);
    }

    private void notify(Application a, Compte user, String event, String title, String message) {
        notifications.notifyUser(user.getId(), user.getEmail(), event, title, message,
                event + "_" + a.getId() + "_" + user.getId());
    }

    private void requireMutable(Application application) {
        referentials.assertYearMutable(application.getOffer().getAnneeUniversitaire());
    }

    private Etudiant lockStudent(Long account) {
        return students.findOneByCompteId(account).orElseThrow(ApplicationService::notEligible);
    }

    private Offer lockOffer(Long offerId) {
        return offers.findOneById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("OFFER_NOT_FOUND", "Offre introuvable."));
    }

    private Application get(Long id) {
        return applications.findById(id).orElseThrow(ApplicationService::notFound);
    }

    private LocalDate today() {
        return LocalDate.ofInstant(clock.now(), OfferService.MOROCCO);
    }

    private static void requireRole(CustomUserDetails user, Role role) {
        if (user.getRole() != role) throw outsideScope();
    }

    private static ForbiddenException notEligible() {
        return new ForbiddenException("APPLICATION_NOT_ELIGIBLE", "Votre inscription ne vous rend pas éligible à cette offre.");
    }

    private static ForbiddenException outsideScope() {
        return new ForbiddenException("APPLICATION_SCOPE", "Cette candidature est hors de votre périmètre.");
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("APPLICATION_NOT_FOUND", "Candidature introuvable.");
    }

    private static void validateInterviewLink(String link) {
        try {
            URI uri = URI.create(link);
            if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null) return;
        } catch (IllegalArgumentException ignored) {
            // Le message de validation reste identique pour toutes les URL invalides.
        }
        throw new BadRequestException("INTERVIEW_LINK", "Renseignez un lien de visioconférence HTTPS valide.");
    }
}
