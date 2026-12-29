import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import ma.ensa.stageensa.StageEnsaApplication;
import ma.ensa.stageensa.accounts.CompteRepository;
import ma.ensa.stageensa.common.ClockProvider;
import ma.ensa.stageensa.conventions.AvenantService;
import ma.ensa.stageensa.conventions.ConventionDtos;
import ma.ensa.stageensa.defenses.DefenseDtos;
import ma.ensa.stageensa.defenses.DefenseService;
import ma.ensa.stageensa.notifications.OutboxMailDispatcherJob;
import ma.ensa.stageensa.security.CustomUserDetails;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.boot.SpringApplication;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.config.TaskManagementConfigUtils;

public final class Rg44Replay {
    enum Scope { COMPANY, OFFER, APP_COMPANY, APP_STUDENT, APP_BOTH, CONVENTION_BOTH, COORDINATORS,
        SUPERVISOR, AMENDMENT, CONVENTION_STUDENT, REMINDER, JURY, CORRECTION_COORD, CORRECTION_JUROR }

    record Event(String type, String prefix, boolean grouped, Scope scope) {}
    record Message(long id, String key, String recipient, String subject, String body) {}
    record Evidence(String event, String schema, String occurrence, List<Message> messages) {}

    static Event event(String type, boolean grouped, Scope scope) {
        return new Event(type, type, grouped, scope);
    }

    private static final List<Event> EVENTS = List.of(
        new Event("ENTREPRISE_VALIDEE", "COMPANY_APPROVED", false, Scope.COMPANY),
        new Event("ENTREPRISE_REFUSEE", "COMPANY_REJECTED", false, Scope.COMPANY),
        event("OFFRE_VALIDEE", false, Scope.OFFER), event("OFFRE_REFUSEE", false, Scope.OFFER),
        new Event("OFFRE_CLOTUREE", "CLOTURE_OFFRE", false, Scope.OFFER),
        event("OFFRE_COMPLETE", true, Scope.APP_COMPANY), event("CANDIDATURE_SOUMISE", true, Scope.APP_COMPANY),
        event("CANDIDATURE_EN_EXAMEN", true, Scope.APP_STUDENT), event("ENTRETIEN_PLANIFIE", true, Scope.APP_STUDENT),
        event("CANDIDATURE_ACCEPTEE", true, Scope.APP_STUDENT), event("CANDIDATURE_REFUSEE", true, Scope.APP_STUDENT),
        event("CANDIDATURE_RETIREE", true, Scope.APP_COMPANY), event("CANDIDATURE_CONFIRMEE", true, Scope.APP_BOTH),
        event("CANDIDATURE_ANNULEE", true, Scope.APP_BOTH), event("ACCEPTATION_EXPIREE", true, Scope.APP_BOTH),
        event("CONVENTION_VALIDEE", true, Scope.CONVENTION_BOTH), event("CONVENTION_REFUSEE", true, Scope.CONVENTION_BOTH),
        event("CONVENTION_ANNULEE", true, Scope.CONVENTION_BOTH), event("CONVENTION_SIGNEE", true, Scope.CONVENTION_BOTH),
        event("CONVENTION_ALERTE", true, Scope.COORDINATORS), event("ENCADRANT_AFFECTE", true, Scope.SUPERVISOR),
        event("AVENANT_APPROUVE", true, Scope.AMENDMENT), event("AVENANT_REFUSE", true, Scope.AMENDMENT),
        event("RAPPORT_RETARD", true, Scope.REMINDER), event("EVALUATION_TUTEUR", false, Scope.CONVENTION_STUDENT),
        event("SOUTENANCE_PLANIFIEE", true, Scope.JURY), event("PV_DISPONIBLE", true, Scope.JURY),
        new Event("CORRECTION_NOTE_DEMANDEE", "CORRECTION_DEMANDEE", true, Scope.CORRECTION_COORD),
        new Event("CORRECTION_NOTE_APPROUVEE", "CORRECTION_DECISION", true, Scope.CORRECTION_JUROR),
        new Event("CORRECTION_NOTE_REFUSEE", "CORRECTION_DECISION", true, Scope.CORRECTION_JUROR));

    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !"jdbc:mysql://127.0.0.1:34382/stageensa_rg44?connectionTimeZone=UTC"
                .equals(System.getenv("STAGEENSA_DB_URL"))) {
            throw new IllegalArgumentException("La recette RG44 exige son propre schéma sur le port 34382.");
        }
        var directory = Path.of(args[0]);
        var app = new SpringApplication(StageEnsaApplication.class);
        // Les trois passages sont déclenchés explicitement pour mesurer chaque résultat.
        app.addInitializers(context -> context.addBeanFactoryPostProcessor(factory ->
                ((BeanDefinitionRegistry) factory).removeBeanDefinition(TaskManagementConfigUtils.SCHEDULED_ANNOTATION_PROCESSOR_BEAN_NAME)));
        try (var context = app.run("--spring.config.location=classpath:/application.properties",
                "--server.address=127.0.0.1", "--server.port=0", "--stageensa.bootstrap.enabled=false",
                "--stageensa.mail.enabled=true", "--spring.mail.host=127.0.0.1", "--spring.mail.port=38088",
                "--spring.mail.properties.mail.smtp.connectiontimeout=1000")) {
            var db = context.getBean(JdbcTemplate.class);
            if (!"stageensa_rg44/34382".equals(db.queryForObject("select concat(database(),'/',@@port)", String.class))) {
                throw new IllegalStateException("Identité de recette incorrecte.");
            }
            var clock = context.getBean(ClockProvider.class);
            var accounts = context.getBean(CompteRepository.class);
            clock.setClock(Clock.fixed(Instant.parse("2027-02-20T12:00:00Z"), ZoneOffset.UTC));
            var amendments = context.getBean(AvenantService.class);
            var company = actor(accounts, "entreprise.05");
            var amendment = amendments.create(21L, company, new AvenantService.Input("Dossier RG44", "Révision des missions",
                    new ConventionDtos.Details("Mesures du pilote", "Documenter les écarts et les mesures.",
                            LocalDate.parse("2027-05-01"), LocalDate.parse("2027-07-01"), false, null)));
            amendments.submit(21L, amendment.id(), company);
            amendments.decide(21L, amendment.id(), actor(accounts, "coord.iid"), "Missions existantes maintenues");
            clock.setClock(Clock.fixed(Instant.parse("2027-06-12T12:00:00Z"), ZoneOffset.UTC));
            var defenses = context.getBean(DefenseService.class);
            var correction = defenses.requestCorrection(9L, actor(accounts, "enseignant.03"),
                    new DefenseDtos.CorrectionInput(null, new BigDecimal("15"), "Vérification de la note saisie"))
                    .corrections().stream().filter(a -> "A_TRAITER".equals(a.statut())).findFirst().orElseThrow();
            defenses.decideCorrection(9L, correction.id(), actor(accounts, "coord.gi"), "Note initiale confirmée");
            clock.setClock(null);

            var manifest = new ArrayList<Evidence>();
            for (var event : EVENTS) {
                var schema = List.of("AVENANT_REFUSE", "CORRECTION_NOTE_REFUSEE").contains(event.type())
                        ? "stageensa_rg44" : "stageensa_test";
                manifest.add(select(db, schema, event));
            }

            db.update("delete from notification_outbox");
            var all = manifest.stream().flatMap(event -> event.messages().stream()).toList();
            for (var message : all) {
                db.update("""
                    insert into notification_outbox (dedup_key,destinataire_email,sujet,corps,statut,tentatives,created_at)
                    values (?,?,?,?,'EN_ATTENTE',0,UTC_TIMESTAMP(6))
                    """, message.key(), message.recipient(), message.subject(), message.body());
            }
            new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(directory.resolve("manifest.json").toFile(), manifest);
            var job = context.getBean(OutboxMailDispatcherJob.class);
            stage(directory, "ready", "outage");
            for (int off = 0; off < all.size(); off += 20) {
                job.dispatchPendingEmails();
                String failed = "statut='EN_ATTENTE' and tentatives=1 and sent_at is null and last_error is not null";
                requireCount(db, failed, Math.min(20, all.size() - off));
                // Mettre le lot vérifié de côté pour que le dispatcher traite le suivant.
                db.update("update notification_outbox set statut='ECHEC' where " + failed);
            }
            db.update("update notification_outbox set statut='EN_ATTENTE' where statut='ECHEC' and tentatives=1");
            requireCount(db, "statut='EN_ATTENTE' and tentatives=1 and sent_at is null and last_error is not null", all.size());
            stage(directory, "outage-verified", "restore");
            for (int off = 0; off < all.size(); off += 20) job.dispatchPendingEmails();
            requireCount(db, "statut='ENVOYEE' and tentatives=1 and sent_at is not null", all.size());
            stage(directory, "restore-verified", "recheck");
            job.dispatchPendingEmails();
            job.dispatchPendingEmails();
            requireCount(db, "statut='ENVOYEE' and tentatives=1 and sent_at is not null", all.size());
            Files.writeString(directory.resolve("state"), "recheck-verified");
        }
    }

    private static CustomUserDetails actor(CompteRepository accounts, String name) {
        return new CustomUserDetails(accounts.findByEmailIgnoreCase(name + "@example.test").orElseThrow());
    }

    private static void stage(Path directory, String state, String next) throws Exception {
        Files.writeString(directory.resolve("state"), state);
        var signal = directory.resolve(next);
        for (int i = 0; i < 300; i++) {
            if (Files.exists(signal)) return;
            Thread.sleep(1000);
        }
        throw new IllegalStateException("Signal absent : " + next);
    }

    private static void requireCount(JdbcTemplate db, String predicate, int expected) {
        if (db.queryForObject("select count(*) from notification_outbox where " + predicate, Integer.class) != expected) {
            throw new IllegalStateException("État outbox inattendu : " + predicate);
        }
    }

    private static Evidence select(JdbcTemplate db, String schema, Event event) {
        var prefix = event.prefix() + "_";
        var sql = """
            select o.id,o.dedup_key,o.destinataire_email,o.sujet,o.corps
            from %1$s.notification_outbox o
            where left(o.dedup_key,length(?))=? and exists (
                select 1 from %1$s.notification n join %1$s.compte c on c.id=n.destinataire_compte_id
                where n.type_evenement=? and c.email=o.destinataire_email
                and binary concat('[StageENSA] ',n.titre)=binary o.sujet and binary n.message=binary o.corps
                and abs(timestampdiff(SECOND,n.created_at,o.created_at))<=2
            )
            order by o.id desc
            """.formatted(schema);
        var rows = db.query(sql, (rs, index) -> new Message(rs.getLong(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5)), prefix, prefix, event.type());
        for (var candidate : rows) {
            var occurrence = event.grouped() ? candidate.key().substring(0, candidate.key().lastIndexOf('_')) : candidate.key();
            var members = rows.stream().filter(row -> event.grouped()
                    ? row.key().substring(0, row.key().lastIndexOf('_')).equals(occurrence)
                    : row.key().equals(occurrence)).toList();
            var recipients = members.stream().map(Message::recipient).sorted().toList();
            long entity = Long.parseLong(occurrence.substring(prefix.length()).split("_", 2)[0]);
            if (recipients.equals(expected(db, schema, event.scope(), entity))
                    && recipients.stream().allMatch(email -> email.endsWith("@example.test"))) {
                return new Evidence(event.type(), schema, occurrence, members);
            }
        }
        throw new IllegalStateException("Aucune occurrence avec destinataires vérifiés : " + event.type());
    }

    private static List<String> expected(JdbcTemplate db, String schema, Scope scope, long entity) {
        String applications = """
            select a.id, student.compte_id student, company.compte_id company, i.filiere_id
            from %1$s.candidature a join %1$s.etudiant student on student.id=a.etudiant_id
            join %1$s.offre o on o.id=a.offre_id join %1$s.entreprise company on company.id=o.entreprise_id
            join %1$s.inscription_universitaire i on i.id=a.inscription_id
            """.formatted(schema);
        String conventions = """
            select c.id,a.student,a.company,a.filiere_id,t.compte_id supervisor from %1$s.convention c
            join applications a on a.id=c.candidature_id left join %1$s.enseignant t on t.id=c.encadrant_id
            """.formatted(schema);
        String recipients = switch (scope) {
            case COMPANY -> "select compte_id from %1$s.entreprise where id=:id";
            case OFFER -> "select e.compte_id from %1$s.offre o join %1$s.entreprise e on e.id=o.entreprise_id where o.id=:id";
            case APP_COMPANY -> "select company from applications where id=:id";
            case APP_STUDENT -> "select student from applications where id=:id";
            case APP_BOTH -> "select student from applications where id=:id union select company from applications where id=:id";
            case CONVENTION_BOTH -> "select student from conventions where id=:id union select company from conventions where id=:id";
            case COORDINATORS -> """
                select q.compte_id from %1$s.coordinateur q join conventions c on c.filiere_id=q.filiere_id
                join %1$s.compte p on p.id=q.compte_id where c.id=:id and p.actif
                """;
            case SUPERVISOR -> "select supervisor from conventions where id=:id";
            case AMENDMENT -> """
                select c.student from conventions c join %1$s.avenant_convention v on v.convention_id=c.id where v.id=:id
                union select c.company from conventions c join %1$s.avenant_convention v on v.convention_id=c.id where v.id=:id
                union select c.supervisor from conventions c join %1$s.avenant_convention v on v.convention_id=c.id where v.id=:id
                """;
            case CONVENTION_STUDENT -> "select student from conventions where id=:id";
            case REMINDER -> "select student from conventions where id=:id union select supervisor from conventions where id=:id";
            case JURY -> """
                select c.student from conventions c join %1$s.soutenance s on s.convention_id=c.id where s.id=:id
                union select e.compte_id from %1$s.membre_jury j join %1$s.enseignant e on e.id=j.enseignant_id
                where j.soutenance_id=:id
                """;
            case CORRECTION_COORD -> """
                select q.compte_id from %1$s.demande_correction_note d join %1$s.soutenance s on s.id=d.soutenance_id
                join conventions c on c.id=s.convention_id join %1$s.coordinateur q on q.filiere_id=c.filiere_id
                join %1$s.compte p on p.id=q.compte_id where d.id=:id and p.actif
                """;
            case CORRECTION_JUROR -> """
                select e.compte_id from %1$s.demande_correction_note d join %1$s.enseignant e on e.id=d.enseignant_id where d.id=:id
                """;
        };
        var query = "with applications as (" + applications + "), conventions as (" + conventions + ") "
                + "select p.email from " + schema + ".compte p where p.id in (" + recipients.formatted(schema) + ") order by p.email";
        var named = new org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate(db);
        return named.queryForList(query, Map.of("id", entity), String.class);
    }
}
