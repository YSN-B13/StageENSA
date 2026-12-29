package ma.ensa.stageensa.conventions;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface AvenantRepository extends JpaRepository<Avenant, Long> {
    Optional<Avenant> findFirstByConventionIdAndStatutOrderByDecidedAtDescIdDesc(Long conventionId, Avenant.Status status);
    List<Avenant> findByConventionIdInAndStatutOrderByDecidedAtDescIdDesc(List<Long> conventionIds, Avenant.Status status);
    Optional<Avenant> findFirstByConventionIdOrderByNumeroAvenantDesc(Long conventionId);
    Optional<Avenant> findByIdAndConventionId(Long id, Long conventionId);
    List<Avenant> findByConventionIdOrderByNumeroAvenantDesc(Long conventionId);
    boolean existsByConventionIdAndStatut(Long conventionId, Avenant.Status status);
}
