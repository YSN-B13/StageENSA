package ma.ensa.stageensa.conventions;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ConventionVersionRepository extends JpaRepository<ConventionVersion, Long> {
    Optional<ConventionVersion> findByConventionIdAndVersionDocument(Long id, int version);
    Optional<ConventionVersion> findFirstByConventionIdOrderByVersionDocumentDesc(Long id);

    @Query("""
            select v.id as id, v.versionDocument as versionDocument, v.empreinte as empreinte,
                   case when v.pdfFinal is null then false else true end as finalDisponible
            from ConventionVersion v where v.conventionId=:id order by v.versionDocument desc
            """)
    List<Summary> summaries(Long id);

    interface Summary {
        Long getId();
        int getVersionDocument();
        String getEmpreinte();
        boolean getFinalDisponible();
    }
}
