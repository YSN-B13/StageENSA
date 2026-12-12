package ma.ensa.stageensa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Point d'entrée Spring Boot déployable en WAR sur WildFly (prototype Phase 0).
 */
@SpringBootApplication
@EnableScheduling
public class StageEnsaApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(StageEnsaApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(StageEnsaApplication.class, args);
    }
}
