import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayInputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import ma.ensa.stageensa.StageEnsaApplication;
import ma.ensa.stageensa.notifications.OutboxMailDispatcherJob;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.scheduling.config.TaskManagementConfigUtils;

public final class SmtpDispatchProbe {
    private static final Set<String> EXPECTED_EVENTS = Set.of(
            "ENTREPRISE_VALIDEE", "ENTREPRISE_REFUSEE", "OFFRE_VALIDEE", "OFFRE_REFUSEE", "OFFRE_CLOTUREE",
            "OFFRE_COMPLETE", "CANDIDATURE_SOUMISE", "CANDIDATURE_EN_EXAMEN", "ENTRETIEN_PLANIFIE",
            "CANDIDATURE_ACCEPTEE", "CANDIDATURE_REFUSEE", "CANDIDATURE_RETIREE", "CANDIDATURE_CONFIRMEE",
            "CANDIDATURE_ANNULEE", "ACCEPTATION_EXPIREE", "CONVENTION_VALIDEE", "CONVENTION_REFUSEE",
            "CONVENTION_ANNULEE", "CONVENTION_SIGNEE", "CONVENTION_ALERTE", "ENCADRANT_AFFECTE",
            "AVENANT_APPROUVE", "AVENANT_REFUSE", "RAPPORT_RETARD", "EVALUATION_TUTEUR", "SOUTENANCE_PLANIFIEE",
            "PV_DISPONIBLE", "CORRECTION_NOTE_DEMANDEE", "CORRECTION_NOTE_APPROUVEE", "CORRECTION_NOTE_REFUSEE",
            "ENTREPRISE_DEMANDE", "ETUDIANT_VALIDE", "ETUDIANT_REFUSE", "ENTRETIEN_ANNULE", "ENTRETIEN_REPLANIFIE",
            "ENTRETIEN_REALISE", "ENTRETIEN_ABSENT", "CONVENTION_NOUVELLE_VERSION");

    public static void main(String[] args) throws Exception {
        String url = System.getenv("STAGEENSA_DB_URL");
        if (args.length != 1 || url == null
                || !url.matches("jdbc:mysql://127\\.0\\.0\\.1:34383/stageensa_smtp83[a-z]?\\?connectionTimeZone=UTC")) {
            throw new IllegalArgumentException("Utiliser le schéma SMTP dédié et fournir le journal du récepteur SMTP.");
        }
        String database = url.substring(url.lastIndexOf('/') + 1, url.indexOf('?'));
        var transcript = Path.of(args[0]);
        require(!Files.exists(transcript), "Le journal du récepteur doit être neuf");
        int closedPort;
        try (var socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            closedPort = socket.getLocalPort();
        }
        require(closedPort != 38156, "Le port du récepteur doit être distinct");

        TreeSet<String> eventTypes = new TreeSet<>();
        int count;
        try (var first = start(closedPort)) {
            var db = first.getBean(JdbcTemplate.class);
            require((database + "/34383/7977ccc4-03c8-11f2-8698-84a93eaeb252").equals(
                    db.queryForObject("select concat(database(),'/',@@port,'/',@@server_uuid)", String.class)),
                    "Instance de recette inattendue");
            require(count(db, "1=1") == 0, "Un schéma SMTP vierge est requis");
            for (String schema : List.of("stageensa_test_final", "stageensa_ext83", "stageensa_workflow83")) {
                int duplicateOrUnkeyed = db.queryForObject("select count(*)-count(distinct dedup_key) from "
                        + schema + ".notification_outbox o join " + schema
                        + ".compte c on c.email=o.destinataire_email where c.email like '%.test'", Integer.class);
                require(duplicateOrUnkeyed == 0, "Clés d’outbox absentes ou dupliquées dans " + schema);
                String relation = """
                        from %1$s.notification_outbox o join %1$s.compte c on c.email=o.destinataire_email
                        join %1$s.notification n on n.destinataire_compte_id=c.id and n.message=o.corps
                        and concat('[StageENSA] ',n.titre)=o.sujet
                        and abs(timestampdiff(second,n.created_at,o.created_at)) <= 1
                        """.formatted(schema);
                eventTypes.addAll(db.queryForList("select distinct n.type_evenement " + relation, String.class));
                db.update("""
                        insert into notification_outbox (dedup_key,destinataire_email,sujet,corps,statut,tentatives,created_at)
                        select distinct concat(?, '/', o.id), o.destinataire_email,o.sujet,o.corps,'EN_ATTENTE',0,o.created_at
                        """.concat(relation).concat(" where o.destinataire_email like '%.test'"), schema);
            }
            var missing = new TreeSet<>(EXPECTED_EVENTS);
            missing.removeAll(eventTypes);
            require(missing.isEmpty(), "Événements absents : " + missing);
            count = count(db, "1=1");
            require(count >= 20, "Corpus SMTP incomplet");
            var firstJob = first.getBean(OutboxMailDispatcherJob.class);
            firstJob.dispatchPendingEmails();
            require(count(db, "statut='EN_ATTENTE' and tentatives=1 and sent_at is null"
                    + " and last_error <> 'SMTP_RESULTAT_INCERTAIN'") == 20, "Panne de connexion");
            require(!Files.exists(transcript), "Aucune remise attendue pendant la panne");
            first.getBean(JavaMailSenderImpl.class).setPort(38156);

            try (var second = start(38156); var workers = Executors.newFixedThreadPool(2)) {
                var secondJob = second.getBean(OutboxMailDispatcherJob.class);
                int passes = (count + 19) / 20;
                var a = workers.submit(() -> { for (int i = 0; i < passes; i++) firstJob.dispatchPendingEmails(); });
                var b = workers.submit(() -> { for (int i = 0; i < passes; i++) secondJob.dispatchPendingEmails(); });
                a.get(120, TimeUnit.SECONDS);
                b.get(120, TimeUnit.SECONDS);
                require(count(db, "statut='ENVOYEE' and sent_at is not null") == count, "Reprise incomplète");
                require(count(db, "tentatives=1") == 20, "Tentatives SMTP supplémentaires inattendues");
                verifyTranscript(db, transcript, count);
            }
        }
        try (var restarted = start(38156)) {
            var job = restarted.getBean(OutboxMailDispatcherJob.class);
            job.dispatchPendingEmails();
            job.dispatchPendingEmails();
            verifyTranscript(restarted.getBean(JdbcTemplate.class), transcript, count);
        }
        System.out.println("PASS panne avant remise, reprise, deux contextes Spring concurrents, redémarrage et rejeu");
        System.out.println("Remises vérifiées : " + count + " ; types : " + eventTypes.size() + " ; " + eventTypes);
    }

    private static ConfigurableApplicationContext start(int smtpPort) {
        var app = new SpringApplication(StageEnsaApplication.class);
        app.addInitializers(context -> context.addBeanFactoryPostProcessor(factory ->
                ((BeanDefinitionRegistry) factory).removeBeanDefinition(
                        TaskManagementConfigUtils.SCHEDULED_ANNOTATION_PROCESSOR_BEAN_NAME)));
        return app.run("--server.address=127.0.0.1", "--server.port=0", "--stageensa.bootstrap.enabled=false",
                "--stageensa.mail.enabled=true", "--spring.mail.host=127.0.0.1", "--spring.mail.port=" + smtpPort);
    }

    private static void verifyTranscript(JdbcTemplate db, Path path, int expected) throws Exception {
        record Payload(String email, String subject, String body) {}
        var outbox = new HashMap<Long, Payload>();
        db.query("select id,destinataire_email,sujet,corps from notification_outbox", row -> {
            outbox.put(row.getLong(1), new Payload(row.getString(2), row.getString(3), row.getString(4)));
        });
        var mapper = new ObjectMapper();
        var mailSession = Session.getInstance(new Properties());
        var seen = new HashSet<Long>();
        var lines = Files.readAllLines(path);
        require(lines.size() == expected, "Nombre de remises physiques inattendu : " + lines.size());
        for (String line : lines) {
            var delivery = mapper.readTree(line);
            var email = new MimeMessage(mailSession, new ByteArrayInputStream(
                    delivery.path("raw").asText().getBytes(StandardCharsets.ISO_8859_1)));
            var id = email.getMessageID();
            require(id != null && id.startsWith("<outbox-"), "Message-ID absent de la remise");
            long outboxId = Long.parseLong(id.substring("<outbox-".length(), id.indexOf('.')));
            var row = outbox.get(outboxId);
            require(row != null && seen.add(outboxId), "Remise inattendue ou doublon pour l'outbox " + outboxId);
            require(row.email().equals(delivery.path("recipient").asText()), "Destinataire incorrect");
            require(row.subject().equals(email.getSubject()), "Sujet incorrect");
            require(normalize(row.body()).equals(normalize((String) email.getContent())), "Corps incorrect");
        }
    }

    private static String normalize(String text) {
        return text.replace("\r\n", "\n").stripTrailing();
    }

    private static int count(JdbcTemplate db, String condition) {
        return db.queryForObject("select count(*) from notification_outbox where " + condition, Integer.class);
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new IllegalStateException(message);
    }
}
