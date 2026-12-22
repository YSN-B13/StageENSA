package ma.ensa.stageensa.applications;

import java.util.Set;

public enum ApplicationStatus {
    SOUMISE, EN_EXAMEN, ENTRETIEN, ACCEPTEE, REFUSEE, RETIREE, CONFIRMEE, ANNULEE, EXPIREE;

    static final Set<ApplicationStatus> ACTIVE = Set.of(SOUMISE, EN_EXAMEN, ENTRETIEN);
}
