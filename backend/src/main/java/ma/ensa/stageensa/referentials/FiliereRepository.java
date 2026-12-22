package ma.ensa.stageensa.referentials;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface FiliereRepository extends JpaRepository<Filiere, Long> {
    List<Filiere> findByActifTrueOrderByCodeAsc();
    Optional<Filiere> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Filiere> findFirstByOrderByIdAsc();

    default Optional<Filiere> lockFirstForBootstrap() {
        return findFirstByOrderByIdAsc();
    }
}
