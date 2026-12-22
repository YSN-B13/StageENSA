package ma.ensa.stageensa.accounts;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Etudiant> findOneByCompteId(Long compteId);
    Optional<Etudiant> findByCompteId(Long compteId);
    boolean existsByNumeroEtudiantIgnoreCase(String numeroEtudiant);
}
