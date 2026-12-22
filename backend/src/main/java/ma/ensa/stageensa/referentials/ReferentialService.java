package ma.ensa.stageensa.referentials;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import ma.ensa.stageensa.common.ConflictException;
import ma.ensa.stageensa.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReferentialService {

    private final FiliereRepository filiereRepository;
    private final AnneeUniversitaireRepository anneeRepository;
    private final CompetenceRepository competenceRepository;
    private final EntityManager entities;

    public ReferentialService(
            FiliereRepository filiereRepository,
            AnneeUniversitaireRepository anneeRepository,
            CompetenceRepository competenceRepository, EntityManager entities) {
        this.filiereRepository = filiereRepository;
        this.anneeRepository = anneeRepository;
        this.competenceRepository = competenceRepository;
        this.entities = entities;
    }

    @Transactional(readOnly = true)
    public List<FiliereDto> listActiveFilieres() {
        return filiereRepository.findByActifTrueOrderByCodeAsc().stream()
                .map(f -> new FiliereDto(f.getId(), f.getCode(), f.getLibelle()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnneeDto> listAcademicYears() {
        return anneeRepository.findAllByOrderByDateDebutDesc().stream()
                .map(a -> new AnneeDto(a.getId(), a.getLibelle(), a.getDateDebut(), a.getDateFin(),
                        a.isActive(), a.isCloturee()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CompetenceDto> listCompetences() {
        return competenceRepository.findAllByOrderByLibelleAsc().stream()
                .map(c -> new CompetenceDto(c.getId(), c.getLibelle()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Filiere getFiliereOrThrow(Long id) {
        return filiereRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("FILIERE_NOT_FOUND", "Filière introuvable."));
    }

    @Transactional(readOnly = true)
    public AnneeUniversitaire getAnneeOrThrow(Long id) {
        return anneeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ACADEMIC_YEAR_NOT_FOUND",
                        "Année universitaire introuvable."));
    }

    /**
     * Garde RG48 : refuse toute mutation rattachée à une année universitaire clôturée.
     */
    public void assertYearMutable(AnneeUniversitaire annee) {
        if (annee != null && !lockAndCheckYearMutable(annee)) {
            throw new ConflictException("ACADEMIC_YEAR_ARCHIVED",
                    "L'année universitaire " + annee.getLibelle() + " est clôturée et archivée en lecture seule.");
        }
    }

    public boolean lockAndCheckYearMutable(AnneeUniversitaire annee) {
        entities.refresh(annee, LockModeType.PESSIMISTIC_READ);
        return !annee.isCloturee();
    }

    public record FiliereDto(Long id, String code, String libelle) {}
    public record AnneeDto(Long id, String libelle, java.time.LocalDate dateDebut,
                           java.time.LocalDate dateFin, boolean active, boolean cloturee) {}
    public record CompetenceDto(Long id, String libelle) {}
}
