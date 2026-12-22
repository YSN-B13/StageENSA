package ma.ensa.stageensa.referentials;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnneeUniversitaireRepository extends JpaRepository<AnneeUniversitaire, Long> {
    List<AnneeUniversitaire> findAllByOrderByDateDebutDesc();
    Optional<AnneeUniversitaire> findByActiveTrue();
    Optional<AnneeUniversitaire> findByLibelle(String libelle);
}
