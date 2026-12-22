package ma.ensa.stageensa.referentials;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompetenceRepository extends JpaRepository<Competence, Long> {
    List<Competence> findAllByOrderByLibelleAsc();
    Optional<Competence> findByLibelleIgnoreCase(String libelle);
}
