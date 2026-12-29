package ma.ensa.stageensa.accounts;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface EntrepriseRepository extends JpaRepository<Entreprise, Long> {
    Optional<Entreprise> findByCompteId(Long compteId);

    @Query("select e.id from Entreprise e where e.compte.id = ?1")
    Optional<Long> findIdByCompteId(Long compteId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Entreprise> findOneById(Long id);
    Page<Entreprise> findByStatutValidationOrderByIdDesc(Entreprise.StatutValidation statut, Pageable pageable);
    Page<Entreprise> findAllByOrderByIdDesc(Pageable pageable);

    @Query("""
        select e from Entreprise e, CompanyTrackAuthorization a
        where a.entrepriseId=e.id and a.filiereId=:track
          and (:statut is null or a.statut=:statut)
        order by e.id desc
        """)
    Page<Entreprise> findInTrack(Long track, Entreprise.StatutValidation statut, Pageable pageable);
}
