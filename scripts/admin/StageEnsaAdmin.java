import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Locale;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

final class StageEnsaAdmin {
    private record Coordinator(long id, Long track, boolean active) {}
    private final Connection db;

    private StageEnsaAdmin(Connection db) { this.db = db; }

    public static void main(String[] args) throws Exception {
        String url = setting("URL");
        if (!url.matches("jdbc:mysql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/stageensa_[a-zA-Z0-9_]+(?:\\?[^\\r\\n#]*)?")) {
            throw new IllegalArgumentException("Cible MySQL locale StageENSA requise.");
        }
        try (var db = DriverManager.getConnection(url, setting("USER"), setting("PASSWORD"))) {
            db.setAutoCommit(false);
            var admin = new StageEnsaAdmin(db);
            try {
                try (var rs = db.createStatement().executeQuery("select concat(database(),'/',@@port,'/',@@server_uuid)")) {
                    if (!rs.next() || !rs.getString(1).equals(setting("TARGET"))) throw new IllegalStateException("Cible MySQL inattendue.");
                }
                admin.run(args);
                db.commit();
            } catch (Exception ex) {
                db.rollback();
                throw ex;
            }
        }
    }

    private void run(String[] args) throws Exception {
        String command = args.length == 0 ? "" : args[0];
        int size = switch(command) {
            case "history" -> 1;
            case "track-create", "track-update", "assign" -> 4;
            case "coordinator-create" -> 5;
            case "disable", "revoke" -> 3;
            case "replace" -> 4;
            default -> throw new IllegalArgumentException("Commandes : history, track-create, track-update, coordinator-create, assign, disable, revoke, replace.");
        };
        if (args.length != size) throw new IllegalArgumentException("Arguments invalides pour " + command);
        if (command.equals("history")) {
            history();
            return;
        }
        String reason = required(args[size - 1], 500);
        // Sérialise les nominations, notamment le contrôle du dernier coordinateur.
        try (var lock = db.createStatement().executeQuery("select id from administration_verrou where id=1 for update")) {
            if (!lock.next()) throw new IllegalStateException("Migration de l’administration manquante.");
        }
        switch(command) {
            case "track-create" -> {
                update("insert into filiere(code,libelle) values (?,?)", code(args[1]), required(args[2], 120));
                history("FILIERE_CREEE", track(args[1]), null, reason);
            }
            case "track-update" -> {
                long id = track(args[1]);
                update("update filiere set libelle=? where id=?", required(args[2], 120), id);
                history("FILIERE_MODIFIEE", id, null, reason);
            }
            case "coordinator-create" -> {
                String address = email(args[1]);
                update("""
                    insert into compte (email,password_hash,role,nom,prenom,actif,created_at,updated_at)
                    values (?,?,'COORDINATEUR',?,?,false,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                    """, address, passwordHash(), required(args[2], 80), required(args[3], 80));
                history("COORDINATEUR_CREE", null, coordinator(address).id(), reason);
            }
            case "assign" -> assign(coordinator(args[1]), track(args[2]), reason);
            case "disable" -> disable(coordinator(args[1]), reason);
            case "replace" -> {
                var old = coordinator(args[1]);
                var next = coordinator(args[2]);
                if (!old.active() || old.track() == null || old.id() == next.id()) {
                    throw new IllegalStateException("Remplacement invalide.");
                }
                assign(next, old.track(), reason);
                disable(old, reason);
                history("COORDINATEUR_REMPLACE", old.track(), old.id(), reason);
            }
            case "revoke" -> {
                var c = coordinator(args[1]);
                update("update compte set session_revision=session_revision+1,updated_at=UTC_TIMESTAMP(6) where id=?", c.id());
                history("SESSIONS_REVOQUEES", c.track(), c.id(), reason);
            }
            default -> throw new IllegalStateException("Commande inconnue.");
        }
    }

    private void assign(Coordinator c, long track, String reason) throws SQLException {
        if (c.track() != null && c.track() != track) {
            throw new IllegalStateException("Ce coordinateur est déjà rattaché à une autre filière.");
        }
        if (c.track() == null) update("insert into coordinateur(compte_id,filiere_id) values (?,?)", c.id(), track);
        if (!c.active()) {
            update("update compte set actif=true,session_revision=session_revision+1,updated_at=UTC_TIMESTAMP(6) where id=?", c.id());
            history("COORDINATEUR_AFFECTE", track, c.id(), reason);
        }
    }

    private void disable(Coordinator c, String reason) throws SQLException {
        if (!c.active() || c.track() == null) throw new IllegalStateException("Coordinateur actif et affecté requis.");
        try (var sql = db.prepareStatement("""
            select count(*) from coordinateur x join compte c on c.id=x.compte_id
            where x.filiere_id=? and c.actif and c.role='COORDINATEUR'
            """)) {
            sql.setLong(1, c.track());
            try (var rs = sql.executeQuery()) {
                rs.next();
                if (rs.getInt(1) <= 1) throw new IllegalStateException("Dernier coordinateur actif de la filière.");
            }
        }
        update("update compte set actif=false,session_revision=session_revision+1,updated_at=UTC_TIMESTAMP(6) where id=?", c.id());
        history("COORDINATEUR_DESACTIVE", c.track(), c.id(), reason);
    }

    private Coordinator coordinator(String address) throws SQLException {
        try (var sql = db.prepareStatement("""
            select c.id,x.filiere_id,c.actif from compte c left join coordinateur x on x.compte_id=c.id
            where c.email=? and c.role='COORDINATEUR' for update
            """)) {
            sql.setString(1, email(address));
            try (var rs = sql.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Coordinateur introuvable.");
                return new Coordinator(rs.getLong(1), rs.getObject(2, Long.class), rs.getBoolean(3));
            }
        }
    }

    private long track(String value) throws SQLException {
        try (var sql = db.prepareStatement("select id from filiere where code=? and actif for update")) {
            sql.setString(1, code(value));
            try (var rs = sql.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Filière active introuvable.");
                return rs.getLong(1);
            }
        }
    }

    private void history() throws SQLException {
        try (var sql = db.createStatement(); var rs = sql.executeQuery("""
            select n.date_action,n.action,coalesce(f.code,''),coalesce(c.email,''),n.operateur,n.motif
            from administration_nomination n left join filiere f on f.id=n.filiere_id
            left join compte c on c.id=n.compte_id order by n.id desc
            """)) {
            while (rs.next()) System.out.printf("%s\t%s\t%s\t%s\t%s\t%s%n",
                rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6));
        }
    }

    private void history(String action, Long track, Long account, String reason) throws SQLException {
        update("""
            insert into administration_nomination(filiere_id,compte_id,action,operateur,motif,date_action)
            values (?,?,?,?,?,UTC_TIMESTAMP(6))
            """, track, account, action, required(System.getProperty("user.name"), 120), reason);
    }

    private void update(String query, Object... values) throws SQLException {
        try (var sql = db.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) sql.setObject(i + 1, values[i]);
            sql.executeUpdate();
        }
    }

    private static String passwordHash() throws Exception {
        var console = System.console();
        char[] password;
        if ("1".equals(System.getenv("STAGEENSA_ADMIN_PASSWORD_STDIN"))) {
            String value = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)).readLine();
            password = value == null ? null : value.toCharArray();
        } else {
            if (console == null || !console.isTerminal()) {
                throw new IllegalStateException("Un terminal local est requis pour la saisie masquée.");
            }
            password = console.readPassword("Mot de passe temporaire : ");
        }
        if (password == null) throw new IllegalArgumentException("Mot de passe obligatoire.");
        try {
            var text = new String(password);
            if (text.length() < 12 || text.getBytes(StandardCharsets.UTF_8).length > 72 || text.isBlank()) {
                throw new IllegalArgumentException("Mot de passe de 12 caractères minimum et 72 octets maximum.");
            }
            return new BCryptPasswordEncoder().encode(text);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static String setting(String name) {
        var result = System.getenv("STAGEENSA_ADMIN_" + name);
        if (result == null || result.isBlank()) throw new IllegalArgumentException("Variable absente : STAGEENSA_ADMIN_" + name);
        return result;
    }

    private static String required(String value, int max) {
        String result = value.strip();
        if (result.isEmpty() || result.length() > max || result.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Champ vide, trop long ou contenant un caractère de contrôle.");
        }
        return result;
    }

    private static String code(String value) {
        String code = required(value, 20).toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z0-9_-]+")) throw new IllegalArgumentException("Code de filière invalide.");
        return code;
    }

    private static String email(String value) {
        String email = required(value, 190).toLowerCase(Locale.ROOT);
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw new IllegalArgumentException("Adresse invalide.");
        return email;
    }
}
