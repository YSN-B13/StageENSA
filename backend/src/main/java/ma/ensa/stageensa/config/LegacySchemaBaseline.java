package ma.ensa.stageensa.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.TreeMap;
import org.flywaydb.core.Flyway;

/** Adoption explicite d'une copie v7 après comparaison à une installation Flyway vierge. */
public final class LegacySchemaBaseline {
    private LegacySchemaBaseline() {
    }

    public static void run(boolean apply) throws SQLException {
        String targetUrl = required("STAGEENSA_DB_URL");
        String referenceUrl = required("STAGEENSA_BASELINE_REFERENCE_URL");
        try (var target = DriverManager.getConnection(targetUrl,
                    required("STAGEENSA_DB_USER"), System.getenv("STAGEENSA_DB_PASSWORD"));
                var reference = DriverManager.getConnection(referenceUrl,
                    required("STAGEENSA_BASELINE_REFERENCE_USER"), System.getenv("STAGEENSA_BASELINE_REFERENCE_PASSWORD"))) {
            String targetSchema = target.getCatalog();
            if (targetSchema == null || !targetSchema.matches("stageensa_[a-z0-9_]+")
                    || targetSchema.equals("stageensa_dev") || targetSchema.equals(reference.getCatalog())) {
                throw new IllegalStateException("Choisissez deux bases différentes et une copie stageensa_* dédiée.");
            }

            var expected = definitions(reference);
            var actual = definitions(target);
            var history = expected.remove("flyway_schema_history");
            if (history == null || expected.size() != 35 || !hasFlywayV7(reference)) {
                throw new IllegalStateException("La référence doit être une installation Flyway v7 complète.");
            }
            if (!expected.equals(actual)) {
                var tables = new java.util.TreeSet<>(expected.keySet());
                tables.addAll(actual.keySet());
                tables.removeIf(name -> java.util.Objects.equals(expected.get(name), actual.get(name)));
                throw new IllegalStateException("Définitions différentes de v7 : " + tables);
            }
            if (apply) {
                Flyway.configure()
                        .dataSource(targetUrl, required("STAGEENSA_DB_USER"), System.getenv("STAGEENSA_DB_PASSWORD"))
                        .baselineVersion("7")
                        .baselineDescription("StageENSA v7 vérifié")
                        .load().baseline();
            }
            System.out.println(apply ? "Baseline Flyway v7 enregistré." : "Schéma v7 vérifié (35 tables).");
        }
    }

    private static Map<String, String> definitions(Connection connection) throws SQLException {
        var result = new TreeMap<String, String>();
        try (var objects = connection.createStatement();
                var definitions = connection.createStatement();
                var rows = objects.executeQuery("SHOW FULL TABLES")) {
            while (rows.next()) {
                String name = rows.getString(1);
                if (!name.matches("[a-z0-9_]+") || !rows.getString(2).equals("BASE TABLE")) {
                    throw new IllegalStateException("Objet inattendu dans le schéma : " + name);
                }
                try (var ddl = definitions.executeQuery("SHOW CREATE TABLE `" + name + "`")) {
                    ddl.next();
                    // Le compteur reflète les données déjà insérées dans la copie.
                    String definition = ddl.getString(2)
                            .replaceFirst("(?m)(^\\) ENGINE=.*?) AUTO_INCREMENT=\\d+", "$1")
                            // Un dump peut expliciter le charset déjà imposé par cette collation.
                            .replace(" CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci", " COLLATE utf8mb4_unicode_ci");
                    result.put(name, definition);
                }
            }
        }
        return result;
    }

    private static boolean hasFlywayV7(Connection reference) throws SQLException {
        try (var statement = reference.createStatement();
                var rows = statement.executeQuery("""
                        SELECT COUNT(*) FROM flyway_schema_history
                        WHERE type = 'SQL' AND success = TRUE
                          AND version IN ('1','1.1','2','3','4','5','6','7')
                        """)) {
            rows.next();
            return rows.getInt(1) == 8;
        }
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Variable requise : " + name);
        }
        return value;
    }
}
