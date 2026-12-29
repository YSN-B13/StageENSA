package ma.ensa.stageensa.conventions;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface SignedDocumentRepository extends JpaRepository<SignedDocument, Long> {
    Optional<SignedDocument> findFirstByConventionIdOrderByVersionDesc(Long conventionId);
    boolean existsByConventionId(Long conventionId);

    @Query("select distinct d.conventionId from SignedDocument d where d.conventionId in :conventionIds")
    List<Long> conventionIdsWithDocument(List<Long> conventionIds);
}
