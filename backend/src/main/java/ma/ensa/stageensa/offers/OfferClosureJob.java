package ma.ensa.stageensa.offers;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OfferClosureJob {
    private static final Logger LOG = LoggerFactory.getLogger(OfferClosureJob.class);
    private final OfferRepository repository;
    private final OfferService service;

    public OfferClosureJob(OfferRepository repository, OfferService service) {
        this.repository = repository;
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${stageensa.offers.closure-delay:PT1M}")
    public void closeDueOffers() {
        for (Long id : repository.publishedDueForClosure(service.today(), PageRequest.of(0, 100))) {
            try {
                service.closeIfDue(id);
            } catch (RuntimeException exception) {
                LOG.warn("Clôture différée pour l’offre {}", id, exception);
            }
        }
    }
}
