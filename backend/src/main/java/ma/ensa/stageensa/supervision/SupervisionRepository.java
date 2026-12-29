package ma.ensa.stageensa.supervision;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class SupervisionRepository {
    record ReportRow(Long id, Long conventionId, String title, String summary, String path, String name, Instant deposited) {}
    record EvaluationRow(Long id, Long tutor, Long author, String appreciation, BigDecimal average,
            BigDecimal finalGrade, Boolean admitted, String mention, Instant date) {}
    private final JdbcTemplate jdbc;

    SupervisionRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    List<ReportRow> reports(Long conventionId) {
        return jdbc.query("""
                SELECT * FROM rapport_avancement WHERE convention_id = ? ORDER BY depose_le DESC, id DESC
                """, (rs, row) -> reportRow(rs), conventionId);
    }

    Instant lastReportAt(Long conventionId) {
        var timestamp = jdbc.queryForObject(
                "select max(depose_le) from rapport_avancement where convention_id=?", Timestamp.class, conventionId);
        return timestamp == null ? null : timestamp.toInstant();
    }

    Optional<ReportRow> report(Long id) {
        return jdbc.query("SELECT * FROM rapport_avancement WHERE id = ?", (rs, row) -> reportRow(rs), id)
                .stream().findFirst();
    }

    private static ReportRow reportRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new ReportRow(rs.getLong("id"), rs.getLong("convention_id"), rs.getString("titre"),
                rs.getString("resume"), rs.getString("chemin"), rs.getString("nom_fichier"),
                rs.getTimestamp("depose_le").toInstant());
    }

    long addReport(Long id, SupervisionDtos.ReportInput input, String path, String filename, Instant now) {
        return insert("""
                INSERT INTO rapport_avancement (convention_id,titre,resume,chemin,nom_fichier,depose_le)
                VALUES (?,?,?,?,?,?)
                """, id, input.titre().strip(), input.resume(), path, filename, Timestamp.from(now));
    }

    List<SupervisionDtos.Comment> comments(Long report) {
        return jdbc.query("""
                SELECT m.id,m.auteur_id,c.nom,c.prenom,m.role,m.tuteur_id,m.contenu,m.created_at
                FROM commentaire_rapport m JOIN compte c ON c.id=m.auteur_id
                WHERE m.rapport_id=? ORDER BY m.created_at,m.id
                """, (rs,row) -> new SupervisionDtos.Comment(rs.getLong("id"), rs.getLong("auteur_id"),
                rs.getString("prenom") + " " + rs.getString("nom"), rs.getString("role"),
                rs.getObject("tuteur_id", Long.class), rs.getString("contenu"), rs.getTimestamp("created_at").toInstant()), report);
    }

    void addComment(Long report, Long author, String role, Long tutor, String body, Instant now) {
        jdbc.update("""
                INSERT INTO commentaire_rapport (rapport_id,auteur_id,role,tuteur_id,contenu,created_at)
                VALUES (?,?,?,?,?,?)
                """, report, author, role, tutor, body, Timestamp.from(now));
    }

    List<SupervisionDtos.Criteria> activeCriteria() {
        return jdbc.query("SELECT id,libelle FROM critere_evaluation WHERE actif=TRUE ORDER BY id",
                (rs,row) -> new SupervisionDtos.Criteria(rs.getLong("id"), rs.getString("libelle")));
    }

    long addCriterion(SupervisionDtos.CriterionInput data) {
        return insert("INSERT INTO critere_evaluation(libelle,actif) VALUES (?,?)", data.libelle().strip(), data.actif());
    }

    boolean setCriterion(Long id, SupervisionDtos.CriterionInput data) {
        return jdbc.update("UPDATE critere_evaluation SET libelle=?,actif=? WHERE id=?",
                data.libelle().strip(), data.actif(), id) != 0;
    }

    Optional<SupervisionDtos.Evaluation> evaluation(Long conventionId) {
        return jdbc.query("SELECT * FROM evaluation_tuteur WHERE convention_id=?", (rs,row) -> new EvaluationRow(
                rs.getLong("id"), rs.getLong("tuteur_id"), rs.getLong("auteur_id"), rs.getString("appreciation"),
                rs.getBigDecimal("moyenne"), rs.getBigDecimal("note_finale"), rs.getObject("admis", Boolean.class),
                rs.getString("mention"), rs.getTimestamp("created_at").toInstant()), conventionId).stream().findFirst()
                .map(r -> new SupervisionDtos.Evaluation(r.id(), r.tutor(), r.author(), r.appreciation(), r.average(),
                        r.finalGrade(), r.admitted(), r.mention(), r.date(), scores(r.id())));
    }

    private List<SupervisionDtos.Score> scores(Long evaluationId) {
        return jdbc.query("SELECT critere_id,libelle,note FROM note_critere_tuteur WHERE evaluation_id=? ORDER BY critere_id",
                (rs,row) -> new SupervisionDtos.Score(rs.getLong("critere_id"), rs.getString("libelle"),
                        rs.getBigDecimal("note")), evaluationId);
    }

    void evaluate(Long id, Long author, Long tutor, String appreciation, BigDecimal average, BigDecimal finalGrade,
            Boolean admitted, String mention, Instant now, List<SupervisionDtos.Criteria> criteria, Map<Long, BigDecimal> notes) {
        long evaluation = insert("""
                INSERT INTO evaluation_tuteur
                  (convention_id,auteur_id,tuteur_id,appreciation,moyenne,note_finale,admis,mention,created_at)
                VALUES (?,?,?,?,?,?,?,?,?)
                """, id, author, tutor, appreciation, average, finalGrade, admitted, mention, Timestamp.from(now));
        jdbc.batchUpdate("INSERT INTO note_critere_tuteur(evaluation_id,critere_id,libelle,note) VALUES (?,?,?,?)",
                criteria, criteria.size(), (ps,c) -> {
                    ps.setLong(1, evaluation);
                    ps.setLong(2, c.id());
                    ps.setString(3, c.libelle());
                    ps.setBigDecimal(4, notes.get(c.id()));
                });
    }

    private long insert(String sql, Object... values) {
        var keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int index = 0; index < values.length; index++) statement.setObject(index + 1, values[index]);
            return statement;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }
}
