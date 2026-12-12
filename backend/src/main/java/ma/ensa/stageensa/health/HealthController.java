package ma.ensa.stageensa.health;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.SpringBootVersion;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Point de contrôle technique Phase 0 / 0.1.
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final HealthProbeService healthProbeService;
    private final Environment environment;

    public HealthController(HealthProbeService healthProbeService, Environment environment) {
        this.healthProbeService = healthProbeService;
        this.environment = environment;
    }

    @GetMapping("/health")
    public Map<String, Object> health(
            @RequestParam(name = "record", defaultValue = "false") boolean record,
            @RequestParam(name = "verifyTx", defaultValue = "false") boolean verifyTx) {
        if (record) {
            healthProbeService.recordProbe("OK");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("javaVersion", System.getProperty("java.version"));
        body.put("springBootVersion", SpringBootVersion.getVersion());
        body.put("activeProfiles", Arrays.asList(environment.getActiveProfiles()));
        body.put("defaultProfiles", Arrays.asList(environment.getDefaultProfiles()));
        body.put("database", healthProbeService.inspectDatabase());
        body.put("jpaProbeCount", healthProbeService.countProbes());
        body.put("scheduledTicks", healthProbeService.getScheduledTicks());
        if (verifyTx) {
            body.put("transactionVerification", healthProbeService.verifyCrudAndRollback());
        }
        return body;
    }
}
