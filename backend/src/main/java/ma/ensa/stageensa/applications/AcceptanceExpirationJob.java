package ma.ensa.stageensa.applications;

import ma.ensa.stageensa.common.ClockProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AcceptanceExpirationJob {
    private static final Logger LOG = LoggerFactory.getLogger(AcceptanceExpirationJob.class);
    private final ApplicationRepository repository;
    private final ApplicationService service;
    private final ClockProvider clock;

    public AcceptanceExpirationJob(ApplicationRepository repository, ApplicationService service, ClockProvider clock) {
        this.repository = repository;
        this.service = service;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${stageensa.applications.expiration-delay:PT1M}")
    public void expireAcceptances() {
        for (Long id : repository.due(clock.now(), PageRequest.of(0, 100))) {
            try {
                service.expire(id);
            } catch (RuntimeException exception) {
                LOG.warn("Expiration différée pour la candidature {}", id, exception);
            }
        }
    }
}
