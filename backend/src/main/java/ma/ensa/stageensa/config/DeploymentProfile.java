package ma.ensa.stageensa.config;

import java.util.Set;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;

public class DeploymentProfile implements EnvironmentPostProcessor, Ordered {
    private static final Set<String> SUPPORTED = Set.of("mysql", "mysql-test", "test");

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String[] profiles = environment.getActiveProfiles();
        if (profiles.length != 1 || !SUPPORTED.contains(profiles[0])) {
            throw new IllegalStateException("Activez explicitement un seul profil StageENSA (mysql, mysql-test ou test).");
        }
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
