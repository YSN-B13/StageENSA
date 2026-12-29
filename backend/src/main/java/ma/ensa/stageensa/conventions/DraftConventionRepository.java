package ma.ensa.stageensa.conventions;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DraftConventionRepository extends JpaRepository<DraftConvention, Long> {
    Optional<DraftConvention> findByApplicationId(Long applicationId);

    interface ApplicationReference {
        Long getApplicationId();
        Long getConventionId();
    }

    @Query("""
        select c.application.id as applicationId, c.id as conventionId
        from DraftConvention c where c.application.id in :applicationIds
        """)
    List<ApplicationReference> applicationReferences(List<Long> applicationIds);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DraftConvention> findOneById(Long id);

    @EntityGraph(attributePaths = {"application.enrollment.etudiant.compte", "application.enrollment.filiere",
            "application.enrollment.anneeUniversitaire", "application.offer.entreprise", "tuteur", "encadrant.compte"})
    @Query("""
        select c from DraftConvention c
        where (:student is null or c.application.enrollment.etudiant.compte.id = :student)
          and (:company is null or c.application.offer.entreprise.compte.id = :company)
          and (:track is null or c.application.enrollment.filiere.id = :track)
          and (:teacher is null or (c.statut in (ma.ensa.stageensa.conventions.ConventionStatus.VALIDEE,
               ma.ensa.stageensa.conventions.ConventionStatus.SIGNEE)
               and exists (select t.id from Enseignant t
               where t = c.encadrant and t.compte.id = :teacher)))
          and (:status is null or c.statut = :status)
        order by c.createdAt desc, c.id desc
        """)
    Page<DraftConvention> scoped(Long student, Long company, Long track, Long teacher,
            ConventionStatus status, Pageable pageable);

    @Query("""
        select count(distinct c.application.etudiantId) from DraftConvention c
        where c.encadrant.id = :teacher and c.application.anneeUniversitaireId = :year
        and c.statut in (ma.ensa.stageensa.conventions.ConventionStatus.VALIDEE,
            ma.ensa.stageensa.conventions.ConventionStatus.SIGNEE)
        """)
    long charge(Long teacher, Long year);

    @Query("""
        select count(c) from DraftConvention c where c.encadrant.id = :teacher
        and c.application.anneeUniversitaireId = :year and c.application.etudiantId = :student
        and c.statut in (ma.ensa.stageensa.conventions.ConventionStatus.VALIDEE,
            ma.ensa.stageensa.conventions.ConventionStatus.SIGNEE)
        """)
    long alreadySupervised(Long teacher, Long year, Long student);

    @Query("""
        select c.id from DraftConvention c where c.application.enrollment.anneeUniversitaire.cloturee = false
        and c.statut not in (ma.ensa.stageensa.conventions.ConventionStatus.SIGNEE,
            ma.ensa.stageensa.conventions.ConventionStatus.ANNULEE)
        and c.dateDebut between :today and :until order by c.id
        """)
    List<Long> unsignedDue(LocalDate today, LocalDate until, Pageable page);

    @Query("""
        select c.id from DraftConvention c where c.application.enrollment.anneeUniversitaire.cloturee = false
        and c.statut = ma.ensa.stageensa.conventions.ConventionStatus.SIGNEE order by c.id
        """)
    List<Long> signedOpenYears(Pageable page);
}
