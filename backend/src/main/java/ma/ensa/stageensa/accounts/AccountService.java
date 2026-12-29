package ma.ensa.stageensa.accounts;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import ma.ensa.stageensa.audit.AuditService;
import ma.ensa.stageensa.common.BadRequestException;
import ma.ensa.stageensa.common.ClockProvider;
import ma.ensa.stageensa.common.ConflictException;
import ma.ensa.stageensa.common.ForbiddenException;
import ma.ensa.stageensa.common.ResourceNotFoundException;
import ma.ensa.stageensa.notifications.NotificationService;
import ma.ensa.stageensa.referentials.AnneeUniversitaire;
import ma.ensa.stageensa.referentials.Filiere;
import ma.ensa.stageensa.referentials.ReferentialService;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class AccountService {

    private final CompteRepository compteRepository;
    private final EtudiantRepository etudiantRepository;
    private final InscriptionUniversitaireRepository inscriptionRepository;
    private final EntrepriseRepository entrepriseRepository;
    private final EnseignantRepository enseignantRepository;
    private final CoordinateurRepository coordinateurRepository;
    private final ReferentialService referentialService;
    private final PasswordEncoder passwordEncoder;
    private final ClockProvider clockProvider;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final SessionRegistry sessionRegistry;
    private final RecruitmentAuthorizations recruitment;

    public AccountService(
            CompteRepository compteRepository,
            EtudiantRepository etudiantRepository,
            InscriptionUniversitaireRepository inscriptionRepository,
            EntrepriseRepository entrepriseRepository,
            EnseignantRepository enseignantRepository,
            CoordinateurRepository coordinateurRepository,
            ReferentialService referentialService,
            PasswordEncoder passwordEncoder,
            ClockProvider clockProvider,
            AuditService auditService,
            NotificationService notificationService,
            SessionRegistry sessionRegistry, RecruitmentAuthorizations recruitment) {
        this.compteRepository = compteRepository;
        this.etudiantRepository = etudiantRepository;
        this.inscriptionRepository = inscriptionRepository;
        this.entrepriseRepository = entrepriseRepository;
        this.enseignantRepository = enseignantRepository;
        this.coordinateurRepository = coordinateurRepository;
        this.referentialService = referentialService;
        this.passwordEncoder = passwordEncoder;
        this.clockProvider = clockProvider;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.sessionRegistry = sessionRegistry;
        this.recruitment = recruitment;
    }

    @Transactional
    public AccountDtos.CompteSummaryDto registerStudent(AccountDtos.StudentRegisterRequest req) {
        String email = normalizeEmail(req.email());
        if (compteRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("EMAIL_ALREADY_EXISTS", "Cette adresse e-mail est déjà utilisée.");
        }
        String numero = req.numeroEtudiant().trim();
        if (etudiantRepository.existsByNumeroEtudiantIgnoreCase(numero)) {
            throw new ConflictException("STUDENT_NUMBER_EXISTS", "Ce numéro étudiant est déjà enregistré.");
        }

        Filiere filiere = referentialService.getFiliereOrThrow(req.filiereId());
        if (!filiere.isActif()) {
            throw new BadRequestException("FILIERE_INACTIVE", "La filière sélectionnée est inactive.");
        }
        AnneeUniversitaire annee = referentialService.getAnneeOrThrow(req.anneeUniversitaireId());
        referentialService.assertYearMutable(annee);
        if (!annee.isActive()) {
            throw new BadRequestException("ACADEMIC_YEAR_INACTIVE", "L’année universitaire sélectionnée est inactive.");
        }

        Instant now = clockProvider.now();
        Compte compte = compteRepository.save(new Compte(
                email,
                hashPassword(req.password()),
                Role.ETUDIANT,
                req.nom().trim(),
                req.prenom().trim(),
                trimOrNull(req.telephone()),
                now));

        Etudiant etudiant = etudiantRepository.save(new Etudiant(compte, numero, Etudiant.Validation.EN_ATTENTE));
        inscriptionRepository.save(new InscriptionUniversitaire(
                etudiant, filiere, annee, req.anneeEtude(), req.anneeEtude() == 5, now));

        return toSummary(compte);
    }

    @Transactional
    public AccountDtos.CompanyDto registerCompany(AccountDtos.CompanyRegisterRequest req) {
        String email = normalizeEmail(req.email());
        if (compteRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("EMAIL_ALREADY_EXISTS", "Cette adresse e-mail est déjà utilisée.");
        }
        Instant now = clockProvider.now();
        Compte compte = compteRepository.save(new Compte(
                email,
                hashPassword(req.password()),
                Role.ENTREPRISE,
                req.nom().trim(),
                req.prenom().trim(),
                trimOrNull(req.telephone()),
                now));

        Entreprise entreprise = entrepriseRepository.save(new Entreprise(
                compte,
                req.raisonSociale().trim(),
                req.secteur().trim(),
                req.ville().trim(),
                req.responsableNom().trim()));
        if (req.filiereIds() == null || req.filiereIds().isEmpty()) {
            throw new BadRequestException("COMPANY_TRACKS_REQUIRED", "Choisissez au moins une filière.");
        }
        for (long track : new java.util.TreeSet<>(req.filiereIds())) requestTrack(entreprise, track);

        return toCompanyDto(entreprise);
    }

    @Transactional
    public AccountDtos.TeacherDto createTeacher(AccountDtos.CreateTeacherRequest req, Long coordinatorCompteId) {
        String email = normalizeEmail(req.email());
        if (compteRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("EMAIL_ALREADY_EXISTS", "Cette adresse e-mail est déjà utilisée.");
        }
        Instant now = clockProvider.now();
        Compte compte = compteRepository.save(new Compte(
                email,
                hashPassword(req.password()),
                Role.ENSEIGNANT,
                req.nom().trim(),
                req.prenom().trim(),
                trimOrNull(req.telephone()),
                now));

        Enseignant enseignant = enseignantRepository.save(new Enseignant(
                compte, trimOrNull(req.specialite()), trimOrNull(req.departement())));

        auditService.record("ENSEIGNANT", enseignant.getId(), "CREATION_ENSEIGNANT",
                "Compte enseignant créé : " + email, coordinatorCompteId);
        return toTeacherDto(enseignant);
    }

    @Transactional
    public AccountDtos.CompanyDto approveCompany(Long entrepriseId, Long coordinatorCompteId) {
        return decideRecruitment(entrepriseId, coordinatorCompteId, null);
    }

    @Transactional
    public AccountDtos.CompanyDto rejectCompany(Long entrepriseId, String motif, Long coordinatorCompteId) {
        String cleanMotif = motif == null ? "" : motif.trim();
        if (cleanMotif.isEmpty()) {
            throw new BadRequestException("MOTIF_REQUIRED", "Le motif de refus est obligatoire.");
        }
        return decideRecruitment(entrepriseId, coordinatorCompteId, cleanMotif);
    }

    private AccountDtos.CompanyDto decideRecruitment(Long companyId, Long actorId, String refusal) {
        var actor = coordinateurRepository.findByCompteId(actorId).filter(c -> c.getCompte().isActif())
                .orElseThrow(() -> new ForbiddenException("COMPANY_TRACK_SCOPE", "Coordinateur actif requis."));
        var track = actor.getFiliere();
        var company = companyForUpdate(companyId);
        long id = recruitment.decide(companyId, track.getId(), actorId, clockProvider.now(), refusal);
        var decisions = recruitment.forCompany(companyId);
        var aggregate = aggregate(decisions);
        company.setStatutValidation(aggregate);
        company.setMotifRefus(aggregate == Entreprise.StatutValidation.REFUSEE ? refusal : null);
        String event = refusal == null ? "ENTREPRISE_VALIDEE" : "ENTREPRISE_REFUSEE";
        auditService.record("ENTREPRISE_FILIERE", id, event, refusal, actorId);
        notificationService.notifyUser(company.getCompte().getId(), company.getCompte().getEmail(), event,
                "Autorisation de recrutement · " + track.getCode(),
                refusal == null ? "Votre demande a été validée pour " + track.getLibelle() + "."
                        : "Votre demande a été refusée pour " + track.getLibelle() + ". Motif : " + refusal,
                event + "_FILIERE_" + id);
        return toCompanyDto(company, decisions.stream().filter(item -> item.filiereId().equals(track.getId())).findFirst().orElseThrow());
    }

    @Transactional
    public java.util.List<RecruitmentAuthorizations.Track> requestRecruitment(Long accountId, Long track) {
        var company = companyForUpdate(companyId(accountId));
        requestTrack(company, track);
        var decisions = recruitment.forCompany(company.getId());
        company.setStatutValidation(aggregate(decisions));
        company.setMotifRefus(null);
        return decisions;
    }

    @Transactional(readOnly = true)
    public java.util.List<RecruitmentAuthorizations.Track> companyRecruitment(Long accountId) {
        return recruitment.forCompany(companyId(accountId));
    }

    private Long companyId(Long accountId) {
        return entrepriseRepository.findIdByCompteId(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("COMPANY_NOT_FOUND", "Entreprise introuvable."));
    }

    private Entreprise companyForUpdate(Long id) {
        return entrepriseRepository.findOneById(id)
                .orElseThrow(() -> new ResourceNotFoundException("COMPANY_NOT_FOUND", "Entreprise introuvable."));
    }

    private void requestTrack(Entreprise company, Long trackId) {
        var track = referentialService.getFiliereOrThrow(trackId);
        if (!track.isActif()) throw new BadRequestException("FILIERE_INACTIVE", "La filière sélectionnée est inactive.");
        long requestId = recruitment.request(company.getId(), trackId);
        auditService.record("ENTREPRISE_FILIERE", requestId, "ENTREPRISE_DEMANDE", null, company.getCompte().getId());
        for (var coordinator : coordinateurRepository.findByFiliereIdAndCompteActifTrue(trackId)) {
            var account = coordinator.getCompte();
            notificationService.notifyUser(account.getId(), account.getEmail(), "ENTREPRISE_DEMANDE",
                    "Demande de recrutement · " + track.getCode(),
                    company.getRaisonSociale() + " souhaite recruter dans votre filière.",
                    "ENTREPRISE_DEMANDE_" + requestId + "_" + account.getId());
        }
    }

    private static Entreprise.StatutValidation aggregate(java.util.List<RecruitmentAuthorizations.Track> items) {
        if (items.stream().anyMatch(t -> t.statut() == Entreprise.StatutValidation.VALIDEE)) return Entreprise.StatutValidation.VALIDEE;
        if (items.stream().anyMatch(t -> t.statut() == Entreprise.StatutValidation.EN_ATTENTE)) return Entreprise.StatutValidation.EN_ATTENTE;
        return Entreprise.StatutValidation.REFUSEE;
    }

    @Transactional
    public AccountDtos.CompteSummaryDto activateAccount(Long compteId, Long coordinatorCompteId) {
        Compte compte = getCompteOrThrow(compteId);
        assertManaged(compte, coordinatorCompteId);
        compte.setActif(true);
        compte.setUpdatedAt(clockProvider.now());
        Compte saved = compteRepository.save(compte);
        auditService.record("COMPTE", saved.getId(), "ACTIVATION_COMPTE", "Compte activé", coordinatorCompteId);
        return toSummary(saved);
    }

    @Transactional
    public AccountDtos.CompteSummaryDto deactivateAccount(Long compteId, Long coordinatorCompteId) {
        if (compteId.equals(coordinatorCompteId)) {
            throw new ConflictException("SELF_DEACTIVATION_FORBIDDEN",
                    "Vous ne pouvez pas désactiver votre propre compte.");
        }
        Compte compte = getCompteOrThrow(compteId);
        assertManaged(compte, coordinatorCompteId);
        compte.setActif(false);
        compte.setUpdatedAt(clockProvider.now());
        Compte saved = compteRepository.save(compte);

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                sessionRegistry.getAllSessions(new CustomUserDetails(saved), false)
                        .forEach(SessionInformation::expireNow);
            }
        });

        auditService.record("COMPTE", saved.getId(), "DESACTIVATION_COMPTE", "Compte désactivé", coordinatorCompteId);
        return toSummary(saved);
    }

    @Transactional(readOnly = true)
    public Page<AccountDtos.CompanyDto> listCompanies(Long actorId, Entreprise.StatutValidation statut, Pageable pageable) {
        var track = coordinateurRepository.findByCompteId(actorId).orElseThrow().getFiliere().getId();
        return entrepriseRepository.findInTrack(track, statut, pageable).map(company -> toCompanyDto(company,
                recruitment.forCompany(company.getId()).stream().filter(item -> item.filiereId().equals(track)).findFirst().orElseThrow()));
    }

    @Transactional(readOnly = true)
    public Page<AccountDtos.CompteSummaryDto> listManaged(Long actorId, Role role, Boolean active,
            Entreprise.StatutValidation companyStatus, Pageable pageable) {
        var actor = coordinateurRepository.findByCompteId(actorId).orElseThrow();
        return compteRepository.findManaged(actor.getFiliere().getId(), role, active, companyStatus, pageable)
                .map(this::toSummary);
    }

    @Transactional
    public AccountDtos.CompanyDto decideCompanyAccount(Long accountId, Long actorId, String rejection) {
        // La première lecture de l'état de l'entreprise doit se faire sous verrou.
        Long companyId = entrepriseRepository.findIdByCompteId(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("COMPANY_NOT_FOUND", "Entreprise introuvable."));
        return rejection == null ? approveCompany(companyId, actorId)
                : rejectCompany(companyId, rejection, actorId);
    }

    @Transactional(readOnly = true)
    public Page<AccountDtos.TeacherDto> listTeachers(Pageable pageable) {
        return enseignantRepository.findAllByOrderByIdDesc(pageable).map(this::toTeacherDto);
    }

    @Transactional(readOnly = true)
    public Page<AccountDtos.StudentListItemDto> listStudentsInCoordinatorScope(Long coordinatorCompteId, Pageable pageable) {
        Coordinateur coord = coordinateurRepository.findByCompteId(coordinatorCompteId)
                .orElseThrow(() -> new ResourceNotFoundException("COORDINATOR_NOT_FOUND", "Profil coordinateur introuvable."));
        return inscriptionRepository.findActiveByFiliereId(coord.getFiliere().getId(), pageable)
                .map(i -> {
                    Etudiant e = i.getEtudiant();
                    Compte c = e.getCompte();
                    return new AccountDtos.StudentListItemDto(
                            c.getId(), e.getId(), c.getEmail(), c.getNom(), c.getPrenom(),
                            e.getNumeroEtudiant(), i.getFiliere().getCode(), i.getFiliere().getLibelle(),
                            i.getAnneeEtude(), i.isEstDerniereAnnee(), i.getAnneeUniversitaire().getLibelle(),
                            c.isActif(), e.getCvPath() != null, e.getStatutValidation(), e.getMotifValidation());
                });
    }

    @Transactional
    public void decideStudent(Long accountId, Long actorId, String refusal) {
        var actor = coordinateurRepository.findByCompteId(actorId)
                .filter(entry -> entry.getCompte().isActif())
                .orElseThrow(() -> new ForbiddenException("ACCOUNT_SCOPE", "Coordinateur actif requis."));
        var account = getCompteOrThrow(accountId);
        var student = validationStudent(accountId);
        var enrollment = currentValidationEnrollment(student);
        if (!account.isActif() || !actor.getFiliere().getId().equals(enrollment.getFiliere().getId())) {
            throw new ForbiddenException("ACCOUNT_SCOPE", "Ce dossier est hors de votre périmètre.");
        }
        if (student.getStatutValidation() != Etudiant.Validation.EN_ATTENTE) {
            throw new ConflictException("STUDENT_ALREADY_DECIDED", "Ce dossier a déjà fait l’objet d’une décision.");
        }
        if (refusal != null && (refusal.isBlank() || refusal.length() > 500)) {
            throw new BadRequestException("REJECTION_REQUIRED", "Saisissez un motif de refus.");
        }
        student.recordValidation(refusal);
        String event = refusal == null ? "ETUDIANT_VALIDE" : "ETUDIANT_REFUSE";
        auditService.record("INSCRIPTION_ETUDIANT", enrollment.getId(), event, refusal, actorId);
        notificationService.notifyUser(accountId, account.getEmail(), event, "Validation de votre dossier étudiant",
                refusal == null ? "Votre dossier a été validé." : "Votre dossier a été refusé. Motif : " + refusal,
                event + "_" + student.getId() + "_" + student.getCycleValidation());
    }

    @Transactional
    public void resubmitStudent(Long accountId) {
        if (!getCompteOrThrow(accountId).isActif()) {
            throw new ForbiddenException("ACCOUNT_SCOPE", "Compte actif requis.");
        }
        var student = validationStudent(accountId);
        var enrollment = currentValidationEnrollment(student);
        if (student.getStatutValidation() != Etudiant.Validation.REFUSE) {
            throw new ConflictException("STUDENT_RESUBMISSION", "Seul un dossier refusé peut être soumis à nouveau.");
        }
        student.resubmitValidation();
        auditService.record("INSCRIPTION_ETUDIANT", enrollment.getId(), "ETUDIANT_RESOUMIS", null, accountId);
    }

    private Etudiant validationStudent(Long accountId) {
        return etudiantRepository.findOneByCompteId(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("STUDENT_NOT_FOUND", "Dossier étudiant introuvable."));
    }

    private InscriptionUniversitaire currentValidationEnrollment(Etudiant student) {
        var enrollment = inscriptionRepository.findTopByEtudiantIdOrderByAnneeUniversitaireDateDebutDesc(student.getId())
                .orElseThrow(() -> new ResourceNotFoundException("ENROLLMENT_NOT_FOUND", "Inscription introuvable."));
        if (!enrollment.getAnneeUniversitaire().isActive()) {
            throw new ConflictException("ACADEMIC_YEAR_INACTIVE", "L’année universitaire n’est plus active.");
        }
        referentialService.assertYearMutable(enrollment.getAnneeUniversitaire());
        return enrollment;
    }

    private Compte getCompteOrThrow(Long compteId) {
        return compteRepository.findOneById(compteId)
                .orElseThrow(() -> new ResourceNotFoundException("ACCOUNT_NOT_FOUND", "Compte introuvable."));
    }

    private void assertManaged(Compte target, Long actorId) {
        if (target.getRole() == Role.COORDINATEUR) {
            throw new ForbiddenException("ACCOUNT_SCOPE", "Ce compte est hors de votre périmètre.");
        }
        if (target.getRole() == Role.ENTREPRISE) {
            var actor = coordinateurRepository.findByCompteId(actorId).orElseThrow();
            var links = recruitment.forCompany(companyId(target.getId()));
            if (links.size() != 1 || !links.getFirst().filiereId().equals(actor.getFiliere().getId())) {
                throw new ForbiddenException("ACCOUNT_SCOPE", "Le compte entreprise dépasse votre périmètre.");
            }
        }
        if (target.getRole() == Role.ETUDIANT) {
            var actor = coordinateurRepository.findByCompteId(actorId).orElseThrow();
            var student = etudiantRepository.findByCompteId(target.getId()).orElseThrow();
            var enrollment = inscriptionRepository
                    .findTopByEtudiantIdOrderByAnneeUniversitaireDateDebutDesc(student.getId()).orElseThrow();
            if (!actor.getFiliere().getId().equals(enrollment.getFiliere().getId())
                    || !enrollment.getAnneeUniversitaire().isActive()) {
                throw new ForbiddenException("ACCOUNT_SCOPE", "Ce compte est hors de votre périmètre.");
            }
            referentialService.assertYearMutable(enrollment.getAnneeUniversitaire());
        }
    }

    private AccountDtos.CompteSummaryDto toSummary(Compte c) {
        return new AccountDtos.CompteSummaryDto(
                c.getId(), c.getEmail(), c.getRole(), c.getNom(), c.getPrenom(),
                c.getTelephone(), c.isActif(), c.getCreatedAt());
    }

    private AccountDtos.CompanyDto toCompanyDto(Entreprise e) {
        Compte c = e.getCompte();
        return new AccountDtos.CompanyDto(
                c.getId(), e.getId(), c.getEmail(), e.getRaisonSociale(), e.getSecteur(),
                e.getVille(), e.getResponsableNom(), e.getStatutValidation(), e.getMotifRefus(), c.isActif());
    }

    private AccountDtos.CompanyDto toCompanyDto(Entreprise e, RecruitmentAuthorizations.Track track) {
        Compte c = e.getCompte();
        return new AccountDtos.CompanyDto(c.getId(), e.getId(), c.getEmail(), e.getRaisonSociale(), e.getSecteur(),
                e.getVille(), e.getResponsableNom(), track.statut(), track.motif(), c.isActif());
    }

    private AccountDtos.TeacherDto toTeacherDto(Enseignant t) {
        Compte c = t.getCompte();
        return new AccountDtos.TeacherDto(
                c.getId(), t.getId(), c.getEmail(), c.getNom(), c.getPrenom(),
                c.getTelephone(), t.getSpecialite(), t.getDepartement(), c.isActif());
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private String hashPassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("PASSWORD_TOO_LONG", "Le mot de passe dépasse 72 octets en UTF-8.");
        }
        return passwordEncoder.encode(password);
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
