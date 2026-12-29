package ma.ensa.stageensa.accounts;

import java.util.List;
import java.util.Set;
import ma.ensa.stageensa.common.ConflictException;
import ma.ensa.stageensa.common.ForbiddenException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RecruitmentAuthorizations {
    public record Track(Long filiereId, String code, String libelle, Entreprise.StatutValidation statut,
            String origine, String motif) {}

    private final JdbcTemplate jdbc;

    RecruitmentAuthorizations(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Track> forCompany(Long companyId) {
        return jdbc.query("""
            select f.id,f.code,f.libelle,l.statut,l.origine,l.motif from entreprise_filiere l
            join filiere f on f.id=l.filiere_id where l.entreprise_id=? order by f.code
            """, (rs,i) -> new Track(rs.getLong(1),rs.getString(2),rs.getString(3),
                Entreprise.StatutValidation.valueOf(rs.getString(4)),rs.getString(5),rs.getString(6)), companyId);
    }

    long request(Long companyId, Long track) {
        if (forCompany(companyId).stream().anyMatch(item -> item.filiereId().equals(track))) {
            throw new ConflictException("RECRUITMENT_ALREADY_REQUESTED", "Une demande existe déjà pour cette filière.");
        }
        jdbc.update("insert into entreprise_filiere(entreprise_id,filiere_id,statut,origine) values (?,?,'EN_ATTENTE','DEMANDEE')",
                companyId, track);
        return id(companyId, track);
    }

    long decide(Long companyId, Long track, Long actor, java.time.Instant at, String refusal) {
        long id = id(companyId, track);
        int changed = jdbc.update("""
            update entreprise_filiere set statut=?, motif=?, decide_par=?, decide_le=?
            where id=? and statut='EN_ATTENTE'
            """, refusal == null ? "VALIDEE" : "REFUSEE", refusal, actor, java.sql.Timestamp.from(at), id);
        if (changed != 1) throw new ConflictException("COMPANY_ALREADY_DECIDED", "Cette filière a déjà pris une décision.");
        return id;
    }

    public void requireAuthorized(Long companyId, Set<Long> trackIds) {
        var granted = forCompany(companyId).stream().filter(item -> item.statut() == Entreprise.StatutValidation.VALIDEE)
                .map(Track::filiereId).toList();
        if (!granted.containsAll(trackIds)) {
            throw new ForbiddenException("COMPANY_TRACK_NOT_AUTHORIZED", "L’entreprise doit être autorisée dans chaque filière ciblée.");
        }
    }

    private long id(Long companyId, Long track) {
        return jdbc.query("select id from entreprise_filiere where entreprise_id=? and filiere_id=?",
                (rs,i) -> rs.getLong(1), companyId, track).stream().findFirst()
                .orElseThrow(() -> new ForbiddenException("COMPANY_TRACK_SCOPE", "Aucune demande dans cette filière."));
    }
}
