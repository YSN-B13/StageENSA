package ma.ensa.stageensa.accounts;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CoordinateurRepository extends JpaRepository<Coordinateur, Long> {
    Optional<Coordinateur> findByCompteId(Long compteId);
    java.util.List<Coordinateur> findByFiliereIdAndCompteActifTrue(Long filiereId);
}
