package ma.ensa.stageensa.parameters;

import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ParametreConfigRepository extends JpaRepository<ParametreConfig, String> {
    List<ParametreConfig> findAllByOrderByCleAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ParametreConfig p where p.cle in ('NOTE_POIDS_JURY', 'NOTE_POIDS_TUTEUR') order by p.cle")
    List<ParametreConfig> lockGradeWeights();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ParametreConfig p where p.cle in :keys order by p.cle")
    List<ParametreConfig> lockDurationBounds(List<String> keys);
}
