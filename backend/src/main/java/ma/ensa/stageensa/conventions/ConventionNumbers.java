package ma.ensa.stageensa.conventions;

import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class ConventionNumbers {
    private final JdbcTemplate jdbc;

    ConventionNumbers(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    String next(int year) {
        jdbc.update("""
                INSERT INTO sequence_convention (annee, dernier) VALUES (?, 1)
                ON DUPLICATE KEY UPDATE dernier = dernier + 1
                """, year);
        int next = jdbc.queryForObject("SELECT dernier FROM sequence_convention WHERE annee = ?", Integer.class, year);
        return String.format(Locale.ROOT, "CONV-%04d-%04d", year, next);
    }
}
