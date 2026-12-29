package ma.ensa.stageensa.applications;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import ma.ensa.stageensa.offers.InternshipType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    boolean existsByOfferId(Long offerId);
    boolean existsByEtudiantIdAndOfferId(Long studentId, Long offerId);
    long countByEtudiantIdAndStatutIn(Long studentId, Set<ApplicationStatus> statuses);
    boolean existsByEtudiantIdAndAnneeUniversitaireIdAndTypeOffreAndStatut(Long studentId, Long yearId,
            InternshipType type, ApplicationStatus status);
    List<Application> findByEtudiantIdAndAnneeUniversitaireIdAndTypeOffreAndStatutOrderById(
            Long studentId, Long yearId, InternshipType type, ApplicationStatus status);

    @Query("""
        select count(a) from Application a where a.offer.id = :offerId and
          (a.statut = ma.ensa.stageensa.applications.ApplicationStatus.CONFIRMEE or
          (a.statut = ma.ensa.stageensa.applications.ApplicationStatus.ACCEPTEE and a.confirmationDeadline > :now))
        """)
    long reserved(Long offerId, Instant now);

    @Query("""
        select count(a) from Application a where a.offer.id = :offerId and
          a.statut = ma.ensa.stageensa.applications.ApplicationStatus.CONFIRMEE
        """)
    long confirmed(Long offerId);

    interface Target {
        Long getId();
        Long getEtudiantId();
        Long getStudentAccount();
        Long getOfferId();
        Long getYearId();
        InternshipType getType();
        ApplicationStatus getStatus();
        Long getCompanyAccount();
    }

    @Query("""
        select a.id as id, a.etudiantId as etudiantId, a.enrollment.etudiant.compte.id as studentAccount,
          a.offer.id as offerId, a.anneeUniversitaireId as yearId, a.typeOffre as type, a.statut as status,
          a.offer.entreprise.compte.id as companyAccount
        from Application a where a.id = :id
        """)
    Optional<Target> target(Long id);

    @Query("""
        select distinct a.offer.id from Application a where a.etudiantId = :studentId
          and a.anneeUniversitaireId = :yearId and a.typeOffre = :type
          and a.statut = ma.ensa.stageensa.applications.ApplicationStatus.ACCEPTEE order by a.offer.id
        """)
    List<Long> acceptedOfferIds(Long studentId, Long yearId, InternshipType type);

    @EntityGraph(attributePaths = {"offer.entreprise", "offer.anneeUniversitaire", "enrollment.etudiant.compte",
            "enrollment.filiere", "enrollment.anneeUniversitaire"})
    @Query("""
        select a from Application a
        where (:student is null or a.enrollment.etudiant.compte.id = :student)
          and (:company is null or a.offer.entreprise.compte.id = :company)
          and (:track is null or a.enrollment.filiere.id = :track)
          and (:status is null or a.statut = :status)
          and (:offerId is null or a.offer.id = :offerId)
        order by a.createdAt desc, a.id desc
        """)
    Page<Application> scopedList(Long student, Long company, Long track,
            ApplicationStatus status, Long offerId, Pageable pageable);

    @Query("""
        select a.id from Application a where a.statut = ma.ensa.stageensa.applications.ApplicationStatus.ACCEPTEE
          and a.confirmationDeadline <= :now and a.offer.anneeUniversitaire.cloturee = false
        order by a.confirmationDeadline, a.id
        """)
    List<Long> due(Instant now, Pageable pageable);
}
