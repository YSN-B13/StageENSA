package ma.ensa.stageensa;

import java.sql.SQLException;
import ma.ensa.stageensa.config.LegacySchemaBaseline;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class StageEnsaApplication {

    public static void main(String[] args) throws SQLException {
        if (args.length == 1 && "--check-legacy-v7".equals(args[0])) {
            LegacySchemaBaseline.run(false);
            return;
        }
        if (args.length == 1 && "--baseline-legacy-v7".equals(args[0])) {
            LegacySchemaBaseline.run(true);
            return;
        }
        SpringApplication.run(StageEnsaApplication.class, args);
    }
}
