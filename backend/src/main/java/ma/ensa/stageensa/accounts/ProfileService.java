package ma.ensa.stageensa.accounts;

import java.util.HashSet;
import java.util.List;
import ma.ensa.stageensa.common.ClockProvider;
import ma.ensa.stageensa.common.BadRequestException;
import ma.ensa.stageensa.common.ForbiddenException;
import ma.ensa.stageensa.common.PdfStorageService;
import ma.ensa.stageensa.common.ResourceNotFoundException;
import ma.ensa.stageensa.parameters.ParametreService;
import ma.ensa.stageensa.referentials.Competence;
import ma.ensa.stageensa.referentials.CompetenceRepository;
import ma.ensa.stageensa.referentials.ReferentialService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProfileService {

    private final CompteRepository compteRepository;
    private final EtudiantRepository etudiantRepository;
    private final InscriptionUniversitaireRepository inscriptionRepository;
    private final EntrepriseRepository entrepriseRepository;
    private final EnseignantRepository enseignantRepository;
    private final CoordinateurRepository coordinateurRepository;
    private final CompetenceRepository competenceRepository;
    private final PdfStorageService pdfStorageService;
    private final ParametreService parametreService;
    private final ClockProvider clockProvider;
    private final ReferentialService referentials;

    public ProfileService(
            CompteRepository compteRepository,
            EtudiantRepository etudiantRepository,
            InscriptionUniversitaireRepository inscriptionRepository,
            EntrepriseRepository entrepriseRepository,
            EnseignantRepository enseignantRepository,
            CoordinateurRepository coordinateurRepository,
            CompetenceRepository competenceRepository,
            PdfStorageService pdfStorageService,
            ParametreService parametreService,
            ClockProvider clockProvider, ReferentialService referentials) {
        this.compteRepository = compteRepository;
        this.etudiantRepository = etudiantRepository;
        this.inscriptionRepository = inscriptionRepository;
        this.entrepriseRepository = entrepriseRepository;
        this.enseignantRepository = enseignantRepository;
        this.coordinateurRepository = coordinateurRepository;
        this.competenceRepository = competenceRepository;
        this.pdfStorageService = pdfStorageService;
        this.parametreService = parametreService;
        this.clockProvider = clockProvider;
        this.referentials = referentials;
    }

    @Transactional(readOnly = true)
    public AccountDtos.MeResponseDto getMyProfile(Long compteId) {
        Compte compte = compteRepository.findById(compteId)
                .orElseThrow(() -> new ResourceNotFoundException("ACCOUNT_NOT_FOUND", "Compte introuvable."));

        AccountDtos.StudentProfileDetails etuDetails = null;
        AccountDtos.CompanyProfileDetails entDetails = null;
        AccountDtos.TeacherProfileDetails ensDetails = null;
        AccountDtos.CoordinatorProfileDetails coordDetails = null;

        switch (compte.getRole()) {
            case ETUDIANT -> {
                Etudiant etu = etudiantRepository.findByCompteId(compteId)
                        .orElseThrow(() -> new ResourceNotFoundException("STUDENT_NOT_FOUND", "Profil étudiant introuvable."));
                InscriptionUniversitaire ins = inscriptionRepository
                        .findTopByEtudiantIdOrderByAnneeUniversitaireDateDebutDesc(etu.getId())
                        .orElse(null);
                List<AccountDtos.CompetenceItem> comps = etu.getCompetences().stream()
                        .map(c -> new AccountDtos.CompetenceItem(c.getId(), c.getLibelle()))
                        .toList();
                etuDetails = new AccountDtos.StudentProfileDetails(
                        etu.getId(),
                        etu.getNumeroEtudiant(),
                        ins != null ? ins.getFiliere().getCode() : null,
                        ins != null ? ins.getFiliere().getLibelle() : null,
                        ins != null ? ins.getFiliere().getId() : null,
                        ins != null ? ins.getAnneeEtude() : 0,
                        ins != null && ins.isEstDerniereAnnee(),
                        ins != null ? ins.getAnneeUniversitaire().getLibelle() : null,
                        etu.getLiensPro(),
                        etu.getCvPath() != null,
                        etu.getCvOriginalName(),
                        comps, etu.getStatutValidation(), etu.getMotifValidation());
            }
            case ENTREPRISE -> {
                Entreprise ent = entrepriseRepository.findByCompteId(compteId)
                        .orElseThrow(() -> new ResourceNotFoundException("COMPANY_NOT_FOUND", "Profil entreprise introuvable."));
                entDetails = new AccountDtos.CompanyProfileDetails(
                        ent.getId(), ent.getRaisonSociale(), ent.getSecteur(), ent.getVille(),
                        ent.getResponsableNom(), ent.getStatutValidation(), ent.getMotifRefus());
            }
            case ENSEIGNANT -> {
                Enseignant ens = enseignantRepository.findByCompteId(compteId)
                        .orElseThrow(() -> new ResourceNotFoundException("TEACHER_NOT_FOUND", "Profil enseignant introuvable."));
                ensDetails = new AccountDtos.TeacherProfileDetails(ens.getId(), ens.getSpecialite(), ens.getDepartement());
            }
            case COORDINATEUR -> {
                Coordinateur coord = coordinateurRepository.findByCompteId(compteId)
                        .orElseThrow(() -> new ResourceNotFoundException("COORDINATOR_NOT_FOUND", "Profil coordinateur introuvable."));
                coordDetails = new AccountDtos.CoordinatorProfileDetails(
                        coord.getId(), coord.getFiliere().getId(),
                        coord.getFiliere().getCode(), coord.getFiliere().getLibelle());
            }
        }

        return new AccountDtos.MeResponseDto(
                compte.getId(), compte.getEmail(), compte.getRole(),
                compte.getNom(), compte.getPrenom(), compte.getTelephone(), compte.isActif(),
                etuDetails, entDetails, ensDetails, coordDetails);
    }

    @Transactional
    public AccountDtos.MeResponseDto updateMyProfile(Long compteId, AccountDtos.UpdateProfileRequest req) {
        Compte compte = compteRepository.findById(compteId)
                .orElseThrow(() -> new ResourceNotFoundException("ACCOUNT_NOT_FOUND", "Compte introuvable."));
        compte.setNom(req.nom().trim());
        compte.setPrenom(req.prenom().trim());
        compte.setTelephone(trimOrNull(req.telephone()));
        compte.setUpdatedAt(clockProvider.now());
        compteRepository.save(compte);

        switch (compte.getRole()) {
            case ETUDIANT -> {
                Etudiant etu = etudiantRepository.findByCompteId(compteId).orElseThrow();
                assertStudentProfileMutable(etu);
                etu.setLiensPro(trimOrNull(req.liensPro()));
                if (req.competenceIds() != null) {
                    List<Competence> found = competenceRepository.findAllById(req.competenceIds());
                    if (found.size() != new HashSet<>(req.competenceIds()).size()) {
                        throw new BadRequestException("COMPETENCE_INCONNUE", "Une compétence sélectionnée est introuvable.");
                    }
                    etu.getCompetences().clear();
                    etu.getCompetences().addAll(new HashSet<>(found));
                }
                etudiantRepository.save(etu);
            }
            case ENTREPRISE -> {
                Entreprise ent = entrepriseRepository.findByCompteId(compteId).orElseThrow();
                if (req.secteur() != null && !req.secteur().isBlank()) ent.setSecteur(req.secteur().trim());
                if (req.ville() != null && !req.ville().isBlank()) ent.setVille(req.ville().trim());
                if (req.responsableNom() != null && !req.responsableNom().isBlank()) {
                    ent.setResponsableNom(req.responsableNom().trim());
                }
                entrepriseRepository.save(ent);
            }
            case ENSEIGNANT -> {
                Enseignant ens = enseignantRepository.findByCompteId(compteId).orElseThrow();
                ens.setSpecialite(trimOrNull(req.specialite()));
                ens.setDepartement(trimOrNull(req.departement()));
                enseignantRepository.save(ens);
            }
            case COORDINATEUR -> {
                // Les champs de base (nom, prénom, téléphone) sont déjà mis à jour.
            }
        }
        return getMyProfile(compteId);
    }

    @Transactional
    public AccountDtos.MeResponseDto uploadMyCv(Long compteId, MultipartFile file) {
        Etudiant etu = etudiantRepository.findOneByCompteId(compteId)
                .orElseThrow(() -> new ForbiddenException("STUDENT_ONLY", "Seul un étudiant peut déposer un CV."));
        assertStudentProfileMutable(etu);
        long maxMo = parametreService.getLongValue("CV_TAILLE_MAX_MO", 5L);
        String newPath = pdfStorageService.storePdf("cv", file, maxMo * 1024L * 1024L);
        String oldPath = etu.getCvPath();
        etu.setCvPath(newPath);
        etu.setCvOriginalName(sanitizeOriginalFilename(file.getOriginalFilename()));
        etudiantRepository.save(etu);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    pdfStorageService.deleteIfExists(oldPath);
                } else if (status == STATUS_ROLLED_BACK) {
                    pdfStorageService.deleteIfExists(newPath);
                }
            }
        });
        return getMyProfile(compteId);
    }

    @Transactional(readOnly = true)
    public CvDownloadResult loadStudentCv(Long etudiantId, Long requesterCompteId, Role requesterRole) {
        Etudiant etu = etudiantRepository.findById(etudiantId)
                .orElseThrow(() -> new ResourceNotFoundException("STUDENT_NOT_FOUND", "Étudiant introuvable."));

        boolean authorized = false;
        if (requesterRole == Role.ETUDIANT && etu.getCompte().getId().equals(requesterCompteId)) {
            authorized = true;
        } else if (requesterRole == Role.COORDINATEUR) {
            Coordinateur coord = coordinateurRepository.findByCompteId(requesterCompteId).orElse(null);
            InscriptionUniversitaire ins = inscriptionRepository
                    .findTopByEtudiantIdOrderByAnneeUniversitaireDateDebutDesc(etu.getId()).orElse(null);
            if (coord != null && ins != null && ins.getAnneeUniversitaire().isActive()
                    && coord.getFiliere().getId().equals(ins.getFiliere().getId())) {
                authorized = true;
            }
        }
        if (!authorized) {
            throw new ForbiddenException("CV_ACCESS_DENIED", "Accès non autorisé à ce CV.");
        }
        Resource resource = pdfStorageService.loadPdf(etu.getCvPath());
        String filename = etu.getCvOriginalName() != null ? etu.getCvOriginalName() : "cv.pdf";
        return new CvDownloadResult(resource, filename);
    }

    public record CvDownloadResult(Resource resource, String filename) {}

    private void assertStudentProfileMutable(Etudiant student) {
        var enrollment = inscriptionRepository
                .findTopByEtudiantIdOrderByAnneeUniversitaireDateDebutDesc(student.getId()).orElseThrow();
        referentials.assertYearMutable(enrollment.getAnneeUniversitaire());
    }

    private String sanitizeOriginalFilename(String name) {
        if (name == null || name.isBlank()) return "cv.pdf";
        String base = name.replaceAll("[^a-zA-Z0-9._-]", "_");
        return base.toLowerCase().endsWith(".pdf") ? base : base + ".pdf";
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
