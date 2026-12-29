package ma.ensa.stageensa.offers;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import ma.ensa.stageensa.accounts.Entreprise;
import ma.ensa.stageensa.common.ConflictException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PublicationDecisions {
    public record Decision(Long filiereId, String libelle, Entreprise.StatutValidation statut,
            String origine, String motif) {}
    private final JdbcTemplate jdbc;

    PublicationDecisions(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    void open(Offer offer) {
        for (var track : offer.getFilieres()) {
            jdbc.update("""
                insert into offre_publication_filiere(offre_id,filiere_id,revision,statut,origine)
                values (?,?,?,'EN_ATTENTE','DEMANDEE')
                """, offer.getId(), track.getId(), offer.getRevisionSoumission());
        }
    }

    long decide(Offer offer, long track, long actor, Instant at, String refusal) {
        int changed = jdbc.update("""
            update offre_publication_filiere set statut=?, motif=?, decide_par=?, decide_le=?
            where offre_id=? and revision=? and filiere_id=? and statut='EN_ATTENTE'
            """, refusal == null ? "VALIDEE" : "REFUSEE", refusal, actor, Timestamp.from(at),
                offer.getId(), offer.getRevisionSoumission(), track);
        if (changed != 1) throw new ConflictException("OFFER_TRACK_ALREADY_DECIDED", "La décision de cette filière est définitive.");
        return jdbc.queryForObject("""
            select id from offre_publication_filiere where offre_id=? and revision=? and filiere_id=?
            """, Long.class, offer.getId(), offer.getRevisionSoumission(), track);
    }

    List<Decision> list(Offer offer, Long track) {
        if (offer.getId() == null || offer.getStatut() == OfferStatus.BROUILLON) return List.of();
        return jdbc.query("""
            select f.id,f.libelle,p.statut,p.origine,p.motif from offre_publication_filiere p
            join filiere f on f.id=p.filiere_id where p.offre_id=? and p.revision=?
            and (? is null or f.id=?) order by f.code
            """, (rs,i) -> new Decision(rs.getLong(1),rs.getString(2),
                Entreprise.StatutValidation.valueOf(rs.getString(3)),rs.getString(4),rs.getString(5)),
                offer.getId(), offer.getRevisionSoumission(), track, track);
    }

    public boolean approved(Offer offer, Long track) {
        return list(offer, track).stream().anyMatch(item -> item.statut() == Entreprise.StatutValidation.VALIDEE);
    }
}
