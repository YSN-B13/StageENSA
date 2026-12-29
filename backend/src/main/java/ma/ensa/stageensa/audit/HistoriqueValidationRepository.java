package ma.ensa.stageensa.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface HistoriqueValidationRepository extends JpaRepository<HistoriqueValidation, Long> {
    @Query("""
        select h from HistoriqueValidation h
        where (
            (h.entiteType not in ('OFFRE', 'CANDIDATURE', 'CONVENTION', 'AVENANT', 'SOUTENANCE', 'INSCRIPTION_ETUDIANT',
                                  'ENTREPRISE_FILIERE', 'PUBLICATION_FILIERE')
                and (h.auteurCompteId = :authorId or h.entiteType in ('ENTREPRISE', 'PARAMETRE', 'ANNEE_UNIVERSITAIRE')))
            or (h.entiteType = 'OFFRE' and exists (
                select f.id from Offer o join o.filieres f where o.id = h.entiteId and f.id = :track))
            or (h.entiteType = 'CANDIDATURE' and exists (
                select a.id from Application a where a.id = h.entiteId and a.enrollment.filiere.id = :track))
            or (h.entiteType = 'INSCRIPTION_ETUDIANT' and exists (
                select i.id from InscriptionUniversitaire i where i.id = h.entiteId and i.filiere.id = :track))
            or (h.entiteType = 'ENTREPRISE_FILIERE' and exists (
                select a.id from CompanyTrackAuthorization a where a.id=h.entiteId and a.filiereId=:track))
            or (h.entiteType = 'PUBLICATION_FILIERE' and exists (
                select p.id from OfferTrackPublication p where p.id=h.entiteId and p.filiereId=:track))
            or (h.entiteType in ('CONVENTION', 'SOUTENANCE') and exists (
                select c.id from DraftConvention c where c.id = h.entiteId and c.application.enrollment.filiere.id = :track))
            or (h.entiteType = 'AVENANT' and exists (
                select a.id from Avenant a, DraftConvention c where a.id = h.entiteId and c.id = a.conventionId
                and c.application.enrollment.filiere.id = :track))
        )
          and (:type is null or h.entiteType = :type)
          and (:decision is null or h.decision = :decision)
        order by h.createdAt desc, h.id desc
        """)
    Page<HistoriqueValidation> findVisible(Long authorId, Long track, String type, String decision, Pageable pageable);
}
