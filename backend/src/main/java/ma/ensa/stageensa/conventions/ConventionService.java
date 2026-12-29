package ma.ensa.stageensa.conventions;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import ma.ensa.stageensa.accounts.*;
import ma.ensa.stageensa.audit.AuditService;
import ma.ensa.stageensa.common.*;
import ma.ensa.stageensa.notifications.NotificationService;
import ma.ensa.stageensa.offers.OfferService;
import ma.ensa.stageensa.parameters.ParametreService;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.core.io.ByteArrayResource;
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
public class ConventionService {
    private final DraftConventionRepository conventions;
    private final ConventionAccess access;
    private final TuteurRepository tutors;
    private final EntrepriseRepository companies;
    private final EnseignantRepository teachers;
    private final SignedDocumentRepository signedDocuments;
    private final ConventionNumbers numbers;
    private final ConventionPdf pdf;
    private final TransactionalPdfStorage uploads;
    private final PdfStorageService storage;
    private final AuditService audit;
    private final NotificationService notifications;
    private final ParametreService parameters;
    private final AvenantRepository amendments;
    private final ClockProvider clock;
    private final ConventionVersionRepository versions;

    ConventionService(DraftConventionRepository conventions, ConventionAccess access, TuteurRepository tutors,
            EntrepriseRepository companies, EnseignantRepository teachers, SignedDocumentRepository signedDocuments,
            ConventionNumbers numbers, ConventionPdf pdf, TransactionalPdfStorage uploads, PdfStorageService storage,
            AuditService audit, NotificationService notifications, ParametreService parameters,
            AvenantRepository amendments, ClockProvider clock, ConventionVersionRepository versions) {
        this.conventions = conventions;
        this.access = access;
        this.tutors = tutors;
        this.companies = companies;
        this.teachers = teachers;
        this.signedDocuments = signedDocuments;
        this.numbers = numbers;
        this.pdf = pdf;
        this.uploads = uploads;
        this.storage = storage;
        this.audit = audit;
        this.notifications = notifications;
        this.parameters = parameters;
        this.amendments = amendments;
        this.clock = clock;
        this.versions = versions;
    }

    @Transactional(readOnly = true)
    public Page<ConventionDtos.View> list(CustomUserDetails user, ConventionStatus status, Pageable page) {
        Long id = user.getCompteId();
        var result = conventions.scoped(user.getRole() == Role.ETUDIANT ? id : null,
                user.getRole() == Role.ENTREPRISE ? id : null,
                user.getRole() == Role.COORDINATEUR ? access.track(user) : null,
                user.getRole() == Role.ENSEIGNANT ? id : null,
                status, PageRequest.of(page.getPageNumber(), Math.min(page.getPageSize(), 50)));
        if (result.isEmpty()) return result.map(c -> view(c, c.original()));
        var ids = result.getContent().stream().map(DraftConvention::getId).toList();
        var effectiveById = new HashMap<Long, ConventionDtos.Details>();
        for (var amendment : amendments.findByConventionIdInAndStatutOrderByDecidedAtDescIdDesc(ids, Avenant.Status.APPROUVEE)) {
            effectiveById.putIfAbsent(amendment.conventionId, amendment.details());
        }
        var withDocument = new HashSet<>(signedDocuments.conventionIdsWithDocument(ids));
        return result.map(c -> view(c, effectiveById.getOrDefault(c.getId(), c.original()), withDocument.contains(c.getId())));
    }

    @Transactional(readOnly = true)
    public ConventionDtos.View detail(Long id, CustomUserDetails user) {
        var c = access.read(id, user);
        return view(c, effective(c));
    }

    public ConventionDtos.View update(Long id, CustomUserDetails user, ConventionDtos.Edit request) {
        var c = access.lock(id, user, Role.ENTREPRISE);
        c.require(ConventionStatus.BROUILLON);
        validateDetails(c, request.dossier());
        var tutor = tutors.findByIdAndEntrepriseId(request.tuteurId(), c.getApplication().getOffer().getEntreprise().getId())
                .orElseThrow(() -> new BadRequestException("TUTEUR_ENTREPRISE", "Choisissez un tuteur de votre entreprise."));
        c.edit(request.dossier(), tutor);
        return view(c, c.original());
    }

    public ConventionDtos.View submit(Long id, CustomUserDetails user) {
        var c = access.lock(id, user, Role.ENTREPRISE);
        c.require(ConventionStatus.BROUILLON);
        requireComplete(c);
        c.transition(ConventionStatus.BROUILLON, ConventionStatus.A_VALIDER, null);
        return view(c, c.original());
    }

    public ConventionDtos.View approve(Long id, CustomUserDetails user) {
        var c = access.lock(id, user, Role.COORDINATEUR);
        c.require(ConventionStatus.A_VALIDER);
        requireComplete(c);
        c.numero = numbers.next(today().getYear());
        c.valideeLe = clock.now();
        c.periodiciteRapports = Math.toIntExact(parameters.getLongValue("RAPPORT_AVANCEMENT_FREQUENCE_JOURS", 15));
        c.delaiRapports = Math.toIntExact(parameters.getLongValue("RAPPORT_AVANCEMENT_DEPOT_APRES_FIN_JOURS", 15));
        var thresholds = parameters.gradeThresholds();
        c.seuilAdmission = thresholds.admission();
        c.seuilAssezBien = thresholds.assezBien();
        c.seuilBien = thresholds.bien();
        c.seuilTresBien = thresholds.tresBien();
        c.transition(ConventionStatus.A_VALIDER, ConventionStatus.VALIDEE, null);
        c.pdfValide = pdf.generate(view(c, c.original()));
        versions.save(new ConventionVersion(id, 1, c.pdfValide));
        decision(c, user, "CONVENTION_VALIDEE", "La convention " + c.numero + " est disponible pour signature.");
        return view(c, c.original());
    }

    public ConventionDtos.View reject(Long id, CustomUserDetails user, String reason) {
        var c = access.lock(id, user, Role.COORDINATEUR);
        c.transition(ConventionStatus.A_VALIDER, ConventionStatus.REFUSEE, reason);
        decision(c, user, "CONVENTION_REFUSEE", "Motif : " + reason);
        return view(c, c.original());
    }

    public ConventionDtos.View correct(Long id, CustomUserDetails user) {
        var c = access.lock(id, user, Role.ENTREPRISE);
        c.transition(ConventionStatus.REFUSEE, ConventionStatus.BROUILLON, null);
        return view(c, c.original());
    }

    public ConventionDtos.View cancel(Long id, CustomUserDetails user, String reason) {
        var c = access.lock(id, user, Role.COORDINATEUR);
        c.cancel(reason);
        decision(c, user, "CONVENTION_ANNULEE", "Motif : " + reason);
        return view(c, c.original());
    }

    @Transactional(readOnly = true)
    public List<ConventionDtos.Supervisor> supervisors(Long id, CustomUserDetails user) {
        if (user.getRole() != Role.COORDINATEUR) throw ConventionAccess.forbidden();
        var c = access.read(id, user);
        Long year = c.getApplication().getEnrollment().getAnneeUniversitaire().getId();
        long limit = parameters.getLongValue("ENCADREMENT_MAX_PAR_ENSEIGNANT", 8);
        return teachers.findByCompteActifTrueOrderByCompteNomAscComptePrenomAsc().stream()
                .map(t -> new ConventionDtos.Supervisor(t.getId(), name(t.getCompte()), t.getDepartement(),
                        conventions.charge(t.getId(), year), limit)).toList();
    }

    public ConventionDtos.View assign(Long id, Long teacherId, CustomUserDetails user) {
        var c = access.lock(id, user, Role.COORDINATEUR);
        c.require(ConventionStatus.VALIDEE);
        ConventionPolicy.beforeStart(c.original().dateDebut(), today());
        var teacher = teachers.findOneById(teacherId).filter(t -> t.getCompte().isActif())
                .orElseThrow(() -> new BadRequestException("ENCADRANT_INACTIF", "Choisissez un enseignant actif."));
        var enrollment = c.getApplication().getEnrollment();
        Long year = enrollment.getAnneeUniversitaire().getId();
        if (conventions.alreadySupervised(teacherId, year, enrollment.getEtudiant().getId()) == 0
                && conventions.charge(teacherId, year) >= parameters.getLongValue("ENCADREMENT_MAX_PAR_ENSEIGNANT", 8)) {
            throw new ConflictException("ENCADRANT_PLAFOND", "Le plafond d’encadrement de cet enseignant est atteint.");
        }
        if (c.encadrant == null || !c.encadrant.getId().equals(teacherId)) {
            c.encadrant = teacher;
            notify(teacher.getCompte(), "ENCADRANT_AFFECTE", "Encadrement d’un stage", "Vous êtes affecté à la convention " + c.numero,
                    "ENCADRANT_AFFECTE_" + id + "_" + clock.now());
        }
        return view(c, c.original());
    }

    public ConventionDtos.View uploadSigned(Long id, CustomUserDetails user, MultipartFile file) {
        if (user.getRole() != Role.ETUDIANT && user.getRole() != Role.ENTREPRISE) throw ConventionAccess.forbidden();
        var c = access.lock(id, user);
        c.require(ConventionStatus.VALIDEE);
        ConventionPolicy.beforeStart(c.original().dateDebut(), today());
        var doc = new SignedDocument();
        doc.conventionId = id;
        doc.version = signedDocuments.findFirstByConventionIdOrderByVersionDesc(id).map(d -> d.version + 1).orElse(1);
        doc.versionPdfValide = currentPdfVersion(id);
        doc.chemin = uploads.store("conventions-signees", file,
                parameters.getLongValue("CONVENTION_SIGNEE_TAILLE_MAX_MO", 10) * 1024 * 1024);
        doc.nomFichier = file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()
                ? c.numero + "-signee.pdf" : file.getOriginalFilename();
        doc.auteurId = user.getCompteId();
        doc.deposeLe = clock.now();
        signedDocuments.save(doc);
        return view(c, c.original());
    }

    public ConventionDtos.View sign(Long id, CustomUserDetails user) {
        var c = access.lock(id, user, Role.COORDINATEUR);
        if (c.getStatut() == ConventionStatus.SIGNEE) return view(c, effective(c));
        c.require(ConventionStatus.VALIDEE);
        requireComplete(c);
        if (c.getEncadrant() == null || !c.getEncadrant().getCompte().isActif() || c.pdfValide == null) {
            throw new ConflictException("SIGNATURE_INCOMPLETE", "La convention validée et un encadrant actif sont requis.");
        }
        var document = signedDocuments.findFirstByConventionIdOrderByVersionDesc(id)
                .orElseThrow(() -> new ConflictException("SIGNATURE_DOCUMENT_REQUIRED", "Déposez le document signé avant validation."));
        if (document.versionPdfValide != currentPdfVersion(id)) {
            throw new ConflictException("SIGNATURE_DOCUMENT_OUTDATED", "Déposez le document signé de la version en vigueur.");
        }
        storage.loadPdf(document.chemin);
        markSigned(c, user);
        return view(c, c.original());
    }

    void finalizeApproval(DraftConvention c, CustomUserDetails actor) {
        requireComplete(c);
        if (c.getEncadrant() == null || !c.getEncadrant().getCompte().isActif()) {
            throw new ConflictException("SIGNATURE_INCOMPLETE", "Un encadrant actif est requis.");
        }
        markSigned(c, actor);
    }

    private void markSigned(DraftConvention c, CustomUserDetails actor) {
        c.transition(ConventionStatus.VALIDEE, ConventionStatus.SIGNEE, null);
        c.signeeLe = clock.now();
        decision(c, actor, "CONVENTION_SIGNEE", "La signature de la convention " + c.numero + " a été enregistrée.");
    }

    private int currentPdfVersion(Long id) {
        return versions.summaries(id).stream().findFirst()
                .map(ConventionVersionRepository.Summary::getVersionDocument).orElse(1);
    }

    public record Download(Resource content, String filename) {}

    @Transactional(readOnly = true)
    public Download document(Long id, CustomUserDetails user, boolean signed) {
        var c = access.read(id, user);
        if (signed) {
            var d = signedDocuments.findFirstByConventionIdOrderByVersionDesc(id)
                    .orElseThrow(() -> new ResourceNotFoundException("DOCUMENT_ABSENT", "Document signé indisponible."));
            return new Download(storage.loadPdf(d.chemin), d.nomFichier);
        }
        if (c.pdfValide == null) {
            throw new ResourceNotFoundException("PDF_ABSENT", "Le PDF est disponible après validation de la convention.");
        }
        return new Download(new ByteArrayResource(c.pdfValide), c.numero + ".pdf");
    }

    @Transactional(readOnly = true)
    public List<ConventionDtos.Tutor> tutors(CustomUserDetails user) {
        if (user.getRole() != Role.ENTREPRISE) throw ConventionAccess.forbidden();
        return tutors.findByEntrepriseCompteIdOrderByNomAscPrenomAsc(user.getCompteId()).stream().map(ConventionService::tutor).toList();
    }

    public ConventionDtos.Tutor createTutor(CustomUserDetails user, ConventionDtos.TutorInput input) {
        if (user.getRole() != Role.ENTREPRISE) throw ConventionAccess.forbidden();
        var company = companies.findByCompteId(user.getCompteId()).orElseThrow(ConventionAccess::forbidden);
        return tutor(tutors.save(new Tuteur(company, input)));
    }

    public ConventionDtos.Details effective(DraftConvention c) {
        return amendments.findFirstByConventionIdAndStatutOrderByDecidedAtDescIdDesc(c.getId(), Avenant.Status.APPROUVEE)
                .map(Avenant::details).orElseGet(c::original);
    }

    static void validateDetails(DraftConvention c, ConventionDtos.Details data) {
        ConventionPolicy.period(data.dateDebut(), data.dateFin(), c.getApplication().getOffer(),
                c.getApplication().getEnrollment().getAnneeUniversitaire());
        ConventionPolicy.gratification(data.gratificationPrevue(), data.montantMensuel());
    }

    private void requireComplete(DraftConvention c) {
        if (c.tuteur == null || c.sujet == null || c.missions == null) {
            throw new ConflictException("CONVENTION_INCOMPLETE", "Complétez le sujet, les missions et le tuteur.");
        }
        validateDetails(c, c.original());
        ConventionPolicy.beforeStart(c.original().dateDebut(), today());
    }

    private ConventionDtos.View view(DraftConvention c, ConventionDtos.Details data) {
        return view(c, data, signedDocuments.existsByConventionId(c.getId()));
    }

    private ConventionDtos.View view(DraftConvention c, ConventionDtos.Details data, boolean hasSignedDocument) {
        var application = c.getApplication();
        var enrollment = application.getEnrollment();
        return new ConventionDtos.View(c.getId(), application.getId(), c.numero, c.getStatut(),
                name(enrollment.getEtudiant().getCompte()), enrollment.getEtudiant().getNumeroEtudiant(),
                enrollment.getFiliere().getLibelle(), enrollment.getAnneeUniversitaire().getLibelle(),
                application.getOffer().getEntreprise().getRaisonSociale(), application.getOffer().getTypeOffre().name(),
                data, c.tuteur == null ? null : tutor(c.tuteur), c.encadrant == null ? null : c.encadrant.getId(),
                c.encadrant == null ? null : name(c.encadrant.getCompte()), c.motifDecision, c.pdfValide != null,
                hasSignedDocument, c.signeeLe, enrollment.getAnneeUniversitaire().isCloturee(),
                c.periodiciteRapports, c.delaiRapports, null);
    }

    void decision(DraftConvention c, CustomUserDetails user, String event, String message) {
        var application = c.getApplication();
        audit.record("CONVENTION", c.getId(), event, c.motifDecision, user.getCompteId());
        String key = event + "_" + c.getId() + "_" + clock.now();
        notify(application.getEnrollment().getEtudiant().getCompte(), event, "Convention de stage", message, key);
        notify(application.getOffer().getEntreprise().getCompte(), event, "Convention de stage", message, key);
    }

    void notify(Compte account, String event, String title, String message, String key) {
        notifications.notifyUser(account.getId(), account.getEmail(), event, title, message, key + "_" + account.getId());
    }

    private static String name(Compte account) { return account.getPrenom() + " " + account.getNom(); }
    private static ConventionDtos.Tutor tutor(Tuteur t) { return new ConventionDtos.Tutor(t.getId(), t.getNomComplet(), t.getEmail(), t.getFonction()); }
    LocalDate today() { return LocalDate.ofInstant(clock.now(), OfferService.MOROCCO); }
}
