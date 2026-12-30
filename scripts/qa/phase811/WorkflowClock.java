import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import ma.ensa.stageensa.StageEnsaApplication;
import ma.ensa.stageensa.common.ClockProvider;
import org.springframework.boot.SpringApplication;

public final class WorkflowClock {
    public static void main(String[] args) throws IOException {
        String db = System.getenv("STAGEENSA_DB_URL");
        if (db == null || !db.matches("jdbc:mysql://127\\.0\\.0\\.1:(?:34382/stageensa_workflow811|34383/stageensa_workflow83)(?:\\?.*)?")) {
            throw new IllegalArgumentException("Le parcours temporel exige la base de recette dédiée.");
        }
        Path time = Path.of(System.getenv("STAGEENSA_QA_CLOCK"));
        var clock = new FileClock(time, ZoneOffset.UTC);
        clock.instant();
        var app = new SpringApplication(StageEnsaApplication.class);
        app.addInitializers(context -> context.getBeanFactory().addBeanPostProcessor(
                new org.springframework.beans.factory.config.BeanPostProcessor() {
                    @Override
                    public Object postProcessBeforeInitialization(Object bean, String name) {
                        if (bean instanceof ClockProvider provider) provider.setClock(clock);
                        return bean;
                    }
                }));
        app.run("--server.address=127.0.0.1", "--server.port=38086", "--stageensa.mail.enabled=false");
    }

    private static final class FileClock extends Clock {
        private final Path source;
        private final ZoneId zone;

        FileClock(Path source, ZoneId zone) {
            this.source = source;
            this.zone = zone;
        }

        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId value) { return new FileClock(source, value); }
        @Override public Instant instant() {
            try {
                return Instant.parse(Files.readString(source).strip());
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }
    }
}
