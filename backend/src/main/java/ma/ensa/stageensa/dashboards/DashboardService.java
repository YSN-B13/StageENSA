package ma.ensa.stageensa.dashboards;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import ma.ensa.stageensa.accounts.CoordinateurRepository;
import ma.ensa.stageensa.accounts.Role;
import ma.ensa.stageensa.audit.AuditService;
import ma.ensa.stageensa.common.*;
import ma.ensa.stageensa.security.CustomUserDetails;
import ma.ensa.stageensa.offers.OfferService;
import ma.ensa.stageensa.supervision.SupervisionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {
    private static final String SIGNED_PLACEMENT = """
            exists (select 1 from candidature a join convention cv on cv.candidature_id=a.id
                    where a.inscription_id=i.id and cv.statut='SIGNEE')
            """;
    private static final String CONVENTION_SCOPE = """
            from convention cv join candidature a on a.id=cv.candidature_id
            join inscription_universitaire i on i.id=a.inscription_id
            join etudiant s on s.id=i.etudiant_id join compte c on c.id=s.compte_id
            where i.filiere_id=? and i.annee_universitaire_id=?
            """;
    private final JdbcTemplate jdbc;
    private final CoordinateurRepository coordinators;
    private final ClockProvider clock;
    private final AuditService audit;
    private final SupervisionService supervision;
    private final String archiveOwner;

    DashboardService(JdbcTemplate jdbc, CoordinateurRepository coordinators, ClockProvider clock, AuditService audit,
            SupervisionService supervision,
            @Value("${stageensa.archive.coordinator-email:}") String archiveOwner) {
        this.jdbc = jdbc;
        this.coordinators = coordinators;
        this.clock = clock;
        this.audit = audit;
        this.supervision = supervision;
        this.archiveOwner = archiveOwner.strip();
    }

    public record Status(Long id, String numero, String statut) {}
    public record Deadline(String type, Long id, String titre, Instant date) {}
    public record Student(long candidaturesActives, List<Status> conventions, List<Deadline> echeances) {}
    public record Company(long offresActives, long candidaturesRecues, long entretiensAVenir, long stagiaires) {}
    public record Teacher(long etudiantsEncadres, long rapportsDisponibles, long soutenancesAVenir, long notesASaisir) {}
    public record Category(String libelle, long nombre) {}
    public record Coordinator(long offres, long etudiants, long places, BigDecimal tauxPlacement, long conventionsEnAttente,
            List<Category> secteurs, List<Category> villes, List<Category> encadrants, boolean peutCloturer) {}

    public Company company(CustomUserDetails user) {
        if (user.getRole() != Role.ENTREPRISE) throw forbidden();
        long account = user.getCompteId();
        Instant now = clock.now();
        var today = now.atZone(OfferService.MOROCCO).toLocalDate();
        return jdbc.queryForObject("""
                select
                  (select count(*) from offre o where o.entreprise_id=e.id and o.statut='PUBLIEE' and o.date_limite>=?),
                  (select count(*) from candidature a join offre o on o.id=a.offre_id where o.entreprise_id=e.id),
                  (select count(*) from entretien t join candidature a on a.id=t.candidature_id join offre o on o.id=a.offre_id
                     where o.entreprise_id=e.id and a.statut='ENTRETIEN' and t.date_heure>?),
                  (select count(distinct a.etudiant_id) from convention cv join candidature a on a.id=cv.candidature_id
                     join offre o on o.id=a.offre_id join annee_universitaire y on y.id=a.annee_universitaire_id
                     where o.entreprise_id=e.id and cv.statut='SIGNEE' and not y.cloturee)
                from entreprise e where e.compte_id=?
                """,(rs,row) -> new Company(rs.getLong(1),rs.getLong(2),rs.getLong(3),rs.getLong(4)),
                today,Timestamp.from(now),account);
    }

    public Teacher teacher(CustomUserDetails user) {
        if (user.getRole() != Role.ENSEIGNANT) throw forbidden();
        var now = Timestamp.from(clock.now());
        return jdbc.queryForObject("""
                select
                  (select count(distinct a.etudiant_id) from convention cv join candidature a on a.id=cv.candidature_id
                     join annee_universitaire y on y.id=a.annee_universitaire_id
                     where cv.encadrant_id=e.id and cv.statut in ('VALIDEE','SIGNEE') and not y.cloturee),
                  (select count(*) from rapport_avancement r join convention cv on cv.id=r.convention_id
                     where cv.encadrant_id=e.id and cv.statut='SIGNEE'),
                  (select count(*) from membre_jury j join soutenance d on d.id=j.soutenance_id
                     where j.enseignant_id=e.id and d.date_heure_debut>?),
                  (select count(*) from membre_jury j join soutenance d on d.id=j.soutenance_id
                     join convention cv on cv.id=d.convention_id join candidature a on a.id=cv.candidature_id
                     join annee_universitaire y on y.id=a.annee_universitaire_id
                     where j.enseignant_id=e.id and j.note is null and d.date_heure_fin<=? and not y.cloturee)
                from enseignant e where e.compte_id=?
                """,(rs,row) -> new Teacher(rs.getLong(1),rs.getLong(2),rs.getLong(3),rs.getLong(4)),
                now,now,user.getCompteId());
    }

    public Student student(CustomUserDetails user) {
        if (user.getRole() != Role.ETUDIANT) throw forbidden();
        Long account = user.getCompteId();
        long active = count("""
                select count(*) from candidature a join etudiant s on s.id=a.etudiant_id
                where s.compte_id=? and (a.statut in ('SOUMISE','EN_EXAMEN','ENTRETIEN')
                or (a.statut='ACCEPTEE' and a.confirmation_deadline > ?))
                """, account, Timestamp.from(clock.now()));
        var conventions = jdbc.query("""
                select cv.id,cv.numero,cv.statut from convention cv join candidature a on a.id=cv.candidature_id
                join etudiant s on s.id=a.etudiant_id where s.compte_id=? order by cv.created_at desc,cv.id desc limit 20
                """, (rs, row) -> new Status(rs.getLong(1), rs.getString(2), rs.getString(3)), account);
        var deadlines = new ArrayList<>(jdbc.query("""
                select type,id,titre,echeance from (
                    select 'CONFIRMATION' type,a.id,o.titre,a.confirmation_deadline echeance from candidature a
                    join etudiant s on s.id=a.etudiant_id join offre o on o.id=a.offre_id
                    where s.compte_id=? and a.statut='ACCEPTEE'
                    union all
                    select 'ENTRETIEN',a.id,o.titre,e.date_heure from entretien e join candidature a on a.id=e.candidature_id
                    join etudiant s on s.id=a.etudiant_id join offre o on o.id=a.offre_id
                    where s.compte_id=? and a.statut='ENTRETIEN'
                    union all
                    select 'SOUTENANCE',d.id,o.titre,d.date_heure_debut from soutenance d
                    join convention cv on cv.id=d.convention_id join candidature a on a.id=cv.candidature_id
                    join etudiant s on s.id=a.etudiant_id join offre o on o.id=a.offre_id where s.compte_id=?
                    union all
                    select 'SIGNATURE',cv.id,o.titre,cv.date_debut from convention cv
                    join candidature a on a.id=cv.candidature_id join annee_universitaire y on y.id=a.annee_universitaire_id
                    join etudiant s on s.id=a.etudiant_id join offre o on o.id=a.offre_id
                    where s.compte_id=? and not y.cloturee and cv.statut not in ('SIGNEE','ANNULEE')
                ) dates where echeance>? order by echeance,type,id limit 15
                """, (rs,row) -> new Deadline(rs.getString(1), rs.getLong(2), rs.getString(3), rs.getTimestamp(4).toInstant()),
                account,account,account,account,Timestamp.from(clock.now())));
        for (var convention : conventions) {
            if (!"SIGNEE".equals(convention.statut())) continue;
            var followup = supervision.followup(convention.id(), user);
            if (followup.prochaineEcheance() == null) continue;
            var due = followup.prochaineEcheance().atTime(23, 59).atZone(OfferService.MOROCCO).toInstant();
            if (due.isAfter(clock.now())) deadlines.add(new Deadline("RAPPORT", convention.id(), convention.numero(), due));
        }
        return new Student(active, conventions, deadlines.stream().sorted(Comparator.comparing(Deadline::date)).limit(15).toList());
    }

    public Coordinator coordinator(CustomUserDetails user, Long year) {
        Long track = track(user);
        checkYear(year);
        var students = " from inscription_universitaire i where i.filiere_id=? and i.annee_universitaire_id=?";
        long total = count("select count(distinct i.etudiant_id)" + students, track, year);
        long placed = count("select count(distinct i.etudiant_id)" + students + " and " + SIGNED_PLACEMENT, track, year);
        var percentage = total == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(placed).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total),2,RoundingMode.HALF_UP);
        var offers = """
                from offre o join offre_filiere f on f.offre_id=o.id join entreprise e on e.id=o.entreprise_id
                where f.filiere_id=? and o.annee_universitaire_id=?
                """;
        var sectors = categories("select e.secteur,count(*) " + offers + " group by e.secteur order by count(*) desc,e.secteur",track,year);
        var cities = categories("select o.ville,count(*) " + offers + " group by o.ville order by count(*) desc,o.ville",track,year);
        var supervisorLoad = categories("""
                select concat(t.prenom,' ',t.nom),count(distinct i.etudiant_id)
                from convention cv join candidature a on a.id=cv.candidature_id
                join inscription_universitaire i on i.id=a.inscription_id join enseignant e on e.id=cv.encadrant_id
                join compte t on t.id=e.compte_id where i.filiere_id=? and i.annee_universitaire_id=?
                and cv.statut in ('VALIDEE','SIGNEE') group by t.id,t.prenom,t.nom order by count(distinct i.etudiant_id) desc,t.nom
                """,track,year);
        long pending = count("select count(*) " + CONVENTION_SCOPE + " and cv.statut='A_VALIDER'",track,year);
        return new Coordinator(count("select count(*) " + offers,track,year),total,placed,percentage,pending,
                sectors,cities,supervisorLoad,canArchive(user));
    }

    public byte[] export(CustomUserDetails user, Long year, String resource) {
        Long track = track(user);
        checkYear(year);
        var query = switch (resource) {
            case "students-without-internship" -> """
                    select s.numero_etudiant as numero,c.nom,c.prenom from inscription_universitaire i
                    join etudiant s on s.id=i.etudiant_id join compte c on c.id=s.compte_id
                    where i.filiere_id=? and i.annee_universitaire_id=? and not
                    """ + SIGNED_PLACEMENT + " order by c.nom,c.prenom,s.id";
            case "conventions" -> "select cv.numero,c.nom,c.prenom,cv.statut,cv.date_debut,cv.date_fin "
                    + CONVENTION_SCOPE + " order by cv.id";
            case "defenses" -> """
                    select d.id,cv.numero,c.nom,c.prenom,r.code as salle,d.date_heure_debut,d.date_heure_fin
                    from soutenance d join salle r on r.id=d.salle_id join convention cv on cv.id=d.convention_id
                    join candidature a on a.id=cv.candidature_id join inscription_universitaire i on i.id=a.inscription_id
                    join etudiant s on s.id=i.etudiant_id join compte c on c.id=s.compte_id
                    where i.filiere_id=? and i.annee_universitaire_id=? order by d.date_heure_debut,d.id
                    """;
            default -> throw new ResourceNotFoundException("EXPORT_MISSING", "Export introuvable.");
        };
        return jdbc.query(query, rs -> {
            var csv = new StringBuilder("\uFEFF");
            var metadata = rs.getMetaData();
            for (int column=1; column<=metadata.getColumnCount(); column++) {
                if (column > 1) csv.append(';');
                csv.append(cell(metadata.getColumnLabel(column)));
            }
            csv.append("\r\n");
            while (rs.next()) {
                for (int column=1; column<=metadata.getColumnCount(); column++) {
                    if (column > 1) csv.append(';');
                    csv.append(cell(rs.getString(column)));
                }
                csv.append("\r\n");
            }
            return csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }, track, year);
    }

    @Transactional
    public Map<String, Boolean> close(Long year, CustomUserDetails user, String reason) {
        track(user);
        if (!canArchive(user)) throw forbidden();
        int changed = jdbc.update("""
                update annee_universitaire set cloturee=true,active=false,cloturee_at=? where id=? and cloturee=false
                """,Timestamp.from(clock.now()),year);
        if (changed == 0) checkYear(year);
        else audit.record("ANNEE_UNIVERSITAIRE",year,"ANNEE_CLOTUREE",reason,user.getCompteId());
        return Map.of("cloturee",true);
    }

    static String cell(String value) {
        if (value == null) return "\"\"";
        var trimmed = value.stripLeading();
        if ((!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)
                || (!value.isEmpty() && "\t\r\n".indexOf(value.charAt(0)) >= 0)) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private Long track(CustomUserDetails user) {
        if (user.getRole() != Role.COORDINATEUR) throw forbidden();
        return coordinators.findByCompteId(user.getCompteId()).orElseThrow(DashboardService::forbidden).getFiliere().getId();
    }

    private boolean canArchive(CustomUserDetails user) {
        return !archiveOwner.isEmpty() && archiveOwner.equalsIgnoreCase(user.getUsername());
    }

    private void checkYear(Long year) {
        if (count("select count(*) from annee_universitaire where id=?",year) == 0)
            throw new ResourceNotFoundException("ACADEMIC_YEAR_NOT_FOUND", "Année universitaire introuvable.");
    }

    private long count(String sql,Object... params) { return jdbc.queryForObject(sql,Long.class,params); }

    private List<Category> categories(String sql,Long track,Long year) {
        return jdbc.query(sql,(rs,row) -> new Category(rs.getString(1),rs.getLong(2)),track,year);
    }

    private static ForbiddenException forbidden() { return new ForbiddenException("DASHBOARD_SCOPE","Accès refusé."); }
}
