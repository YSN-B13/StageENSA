package ma.ensa.stageensa.conventions;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface TuteurRepository extends JpaRepository<Tuteur, Long> {
    List<Tuteur> findByEntrepriseCompteIdOrderByNomAscPrenomAsc(Long owner);
    Optional<Tuteur> findByIdAndEntrepriseId(Long id, Long company);
}
