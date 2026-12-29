package ma.ensa.stageensa.accounts;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CompteRepository extends JpaRepository<Compte, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<Compte> findOneById(Long id);

    Optional<Compte> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRole(Role role);
    Page<Compte> findByRole(Role role, Pageable pageable);

    @Query("""
        select c from Compte c
        where (:role is null or c.role = :role)
          and (:active is null or c.actif = :active)
          and (c.role = ma.ensa.stageensa.accounts.Role.ENSEIGNANT
               or exists (select a.id from Entreprise e, CompanyTrackAuthorization a
                          where e.compte=c and a.entrepriseId=e.id and a.filiereId=:filiereId)
               or exists (select 1 from InscriptionUniversitaire i
                          where i.etudiant.compte = c and i.filiere.id = :filiereId
                            and i.anneeUniversitaire.active = true and i.anneeUniversitaire.cloturee = false))
          and (:companyStatus is null or exists (select 1 from Entreprise e, CompanyTrackAuthorization a
              where e.compte=c and a.entrepriseId=e.id and a.filiereId=:filiereId and a.statut=:companyStatus))
        order by c.id desc
        """)
    Page<Compte> findManaged(Long filiereId, Role role, Boolean active,
            Entreprise.StatutValidation companyStatus, Pageable pageable);
}
