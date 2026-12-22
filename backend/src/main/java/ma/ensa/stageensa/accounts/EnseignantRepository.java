package ma.ensa.stageensa.accounts;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnseignantRepository extends JpaRepository<Enseignant, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    java.util.Optional<Enseignant> findOneById(Long id);
    java.util.List<Enseignant> findByCompteActifTrueOrderByCompteNomAscComptePrenomAsc();
    Optional<Enseignant> findByCompteId(Long compteId);
    Page<Enseignant> findAllByOrderByIdDesc(Pageable pageable);
}
