package ma.ensa.stageensa.conventions;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface SignedDocumentRepository extends JpaRepository<SignedDocument, Long> {
    Optional<SignedDocument> findFirstByConventionIdOrderByVersionDesc(Long conventionId);
    boolean existsByConventionId(Long conventionId);
}
