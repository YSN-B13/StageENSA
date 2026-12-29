package ma.ensa.stageensa.offers;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface OfferRepository extends JpaRepository<Offer, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Offer> findOneById(Long id);

    @Query("""
        select o from Offer o
        where (:publishedOnly = false or
            (o.statut = ma.ensa.stageensa.offers.OfferStatus.PUBLIEE and o.dateLimite >= :today
             and o.anneeUniversitaire.cloturee = false and exists (
               select p.id from OfferTrackPublication p, InscriptionUniversitaire i
               where p.offreId=o.id and p.revision=o.revisionSoumission and p.filiereId=i.filiere.id
                 and p.statut=ma.ensa.stageensa.accounts.Entreprise.StatutValidation.VALIDEE
                 and i.etudiant.compte.id=:student and i.anneeUniversitaire=o.anneeUniversitaire)))
          and (:owner is null or o.entreprise.compte.id = :owner)
          and (:track is null or exists (select f.id from Offer ox join ox.filieres f
                    where ox = o and f.id = :track))
          and (:status is null or o.statut = :status
               or (:track is not null and :status=ma.ensa.stageensa.offers.OfferStatus.EN_ATTENTE and
                   o.statut=ma.ensa.stageensa.offers.OfferStatus.PUBLIEE and exists (
                       select p.id from OfferTrackPublication p where p.offreId=o.id and p.revision=o.revisionSoumission
                         and p.filiereId=:track and p.statut=ma.ensa.stageensa.accounts.Entreprise.StatutValidation.EN_ATTENTE)))
          and (:type is null or o.typeOffre = :type)
          and (:company is null or o.entreprise.id = :company)
          and (:skill is null or exists (select s.id from Offer ox join ox.competences s
                    where ox = o and s.id = :skill))
          and (:city is null or lower(o.ville) = lower(:city))
          and (:search is null or locate(lower(:search), lower(o.titre)) > 0
               or locate(lower(:search), lower(o.description)) > 0
               or locate(lower(:search), lower(o.entreprise.raisonSociale)) > 0)
        order by o.dateLimite asc, o.id desc
        """)
    Page<Offer> search(boolean publishedOnly, LocalDate today, Long owner, Long track, Long student,
            OfferStatus status, InternshipType type, Long company, Long skill, String city,
            String search, Pageable pageable);

    @Query("""
        select o.id from Offer o
        where o.statut = ma.ensa.stageensa.offers.OfferStatus.PUBLIEE
          and o.anneeUniversitaire.cloturee = false
          and (o.dateLimite < :today or o.nbPlaces <= (
              select count(a) from Application a where a.offer = o
                and a.statut = ma.ensa.stageensa.applications.ApplicationStatus.CONFIRMEE))
        order by o.dateLimite, o.id
        """)
    java.util.List<Long> publishedDueForClosure(LocalDate today, Pageable batch);

    @Query("""
        select distinct new ma.ensa.stageensa.offers.OfferDtos$Choice(o.entreprise.id, o.entreprise.raisonSociale)
        from Offer o where o.statut = ma.ensa.stageensa.offers.OfferStatus.PUBLIEE
          and o.dateLimite >= :today and o.anneeUniversitaire.cloturee = false
          and (:owner is null or o.entreprise.compte.id=:owner)
          and exists (select p.id from OfferTrackPublication p
            where p.offreId=o.id and p.revision=o.revisionSoumission
            and p.statut=ma.ensa.stageensa.accounts.Entreprise.StatutValidation.VALIDEE
            and (:track is null or p.filiereId=:track)
            and (:student is null or exists (select i.id from InscriptionUniversitaire i
                where i.etudiant.compte.id=:student and i.anneeUniversitaire=o.anneeUniversitaire
                  and i.filiere.id=p.filiereId)))
        order by o.entreprise.raisonSociale, o.entreprise.id
        """)
    java.util.List<OfferDtos.Choice> catalogCompanies(LocalDate today, Long student, Long track, Long owner);
}
