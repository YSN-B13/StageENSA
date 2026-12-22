package ma.ensa.stageensa.conventions;

import ma.ensa.stageensa.accounts.CoordinateurRepository;
import ma.ensa.stageensa.accounts.Role;
import ma.ensa.stageensa.common.ForbiddenException;
import ma.ensa.stageensa.common.ResourceNotFoundException;
import ma.ensa.stageensa.referentials.ReferentialService;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.stereotype.Component;

@Component
public class ConventionAccess {
    private final DraftConventionRepository conventions;
    private final CoordinateurRepository coordinators;
    private final ReferentialService referentials;

    public ConventionAccess(DraftConventionRepository conventions, CoordinateurRepository coordinators,
            ReferentialService referentials) {
        this.conventions = conventions;
        this.coordinators = coordinators;
        this.referentials = referentials;
    }

    public DraftConvention read(Long id, CustomUserDetails user) {
        var convention = conventions.findById(id).orElseThrow(ConventionAccess::missing);
        check(convention, user);
        return convention;
    }

    public DraftConvention lock(Long id, CustomUserDetails user, Role expected) {
        if (user.getRole() != expected) throw forbidden();
        return lock(id, user);
    }

    public DraftConvention lock(Long id, CustomUserDetails user) {
        var convention = conventions.findOneById(id).orElseThrow(ConventionAccess::missing);
        check(convention, user);
        referentials.assertYearMutable(convention.getApplication().getEnrollment().getAnneeUniversitaire());
        return convention;
    }

    Long track(CustomUserDetails user) {
        return coordinators.findByCompteId(user.getCompteId()).orElseThrow(ConventionAccess::forbidden)
                .getFiliere().getId();
    }

    private void check(DraftConvention c, CustomUserDetails user) {
        var application = c.getApplication();
        var enrollment = application.getEnrollment();
        var id = user.getCompteId();
        boolean allowed = switch (user.getRole()) {
            case ETUDIANT -> enrollment.getEtudiant().getCompte().getId().equals(id);
            case ENTREPRISE -> application.getOffer().getEntreprise().getCompte().getId().equals(id);
            case COORDINATEUR -> enrollment.getFiliere().getId().equals(track(user));
            case ENSEIGNANT -> c.getEncadrant() != null && c.getEncadrant().getCompte().getId().equals(id)
                    && (c.getStatut() == ConventionStatus.VALIDEE || c.getStatut() == ConventionStatus.SIGNEE);
        };
        if (!allowed) throw forbidden();
    }

    public static ForbiddenException forbidden() {
        return new ForbiddenException("CONVENTION_SCOPE", "Ce stage est hors de votre périmètre.");
    }

    private static ResourceNotFoundException missing() {
        return new ResourceNotFoundException("CONVENTION_NOT_FOUND", "Convention introuvable.");
    }
}
