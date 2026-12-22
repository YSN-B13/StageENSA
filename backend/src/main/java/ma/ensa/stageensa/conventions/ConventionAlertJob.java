package ma.ensa.stageensa.conventions;

import java.time.LocalDate;
import ma.ensa.stageensa.accounts.CoordinateurRepository;
import ma.ensa.stageensa.common.ClockProvider;
import ma.ensa.stageensa.notifications.NotificationOutboxRepository;
import ma.ensa.stageensa.notifications.NotificationService;
import ma.ensa.stageensa.offers.OfferService;
import ma.ensa.stageensa.parameters.ParametreService;
import ma.ensa.stageensa.referentials.ReferentialService;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class ConventionAlertJob {
    private final DraftConventionRepository conventions;
    private final CoordinateurRepository coordinators;
    private final NotificationOutboxRepository outbox;
    private final NotificationService notifications;
    private final ParametreService parameters;
    private final ReferentialService referentials;
    private final ClockProvider clock;
    private final TransactionTemplate transaction;

    public ConventionAlertJob(DraftConventionRepository conventions, CoordinateurRepository coordinators,
            NotificationOutboxRepository outbox, NotificationService notifications, ParametreService parameters,
            ReferentialService referentials, ClockProvider clock, PlatformTransactionManager transactions) {
        this.conventions = conventions;
        this.coordinators = coordinators;
        this.outbox = outbox;
        this.notifications = notifications;
        this.parameters = parameters;
        this.referentials = referentials;
        this.clock = clock;
        transaction = new TransactionTemplate(transactions);
        transaction.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Scheduled(fixedDelayString = "${stageensa.conventions.alert-delay:PT5M}")
    public void run() {
        LocalDate today = LocalDate.ofInstant(clock.now(), OfferService.MOROCCO);
        LocalDate until = today.plusDays(parameters.getLongValue("CONVENTION_ALERTE_JOURS", 7));
        for (int page = 0; ; page++) {
            var ids = conventions.unsignedDue(today, until, PageRequest.of(page, 100));
            for (Long id : ids) {
                try {
                    transaction.executeWithoutResult(status -> check(id, today, until));
                } catch (RuntimeException ex) {
                    LoggerFactory.getLogger(getClass()).warn("Alerte convention différée pour {}", id, ex);
                }
            }
            if (ids.size() < 100) return;
        }
    }

    private void check(Long id, LocalDate today, LocalDate until) {
        var c = conventions.findOneById(id).orElse(null);
        if (c == null || c.getStatut() == ConventionStatus.SIGNEE || c.getStatut() == ConventionStatus.ANNULEE) return;
        var enrollment = c.getApplication().getEnrollment();
        LocalDate start = c.original().dateDebut();
        if (start.isBefore(today) || start.isAfter(until)
                || !referentials.lockAndCheckYearMutable(enrollment.getAnneeUniversitaire())) return;
        for (var coordinator : coordinators.findByFiliereIdAndCompteActifTrue(enrollment.getFiliere().getId())) {
            var account = coordinator.getCompte();
            String key = "CONVENTION_ALERTE_" + id + "_" + start + "_" + account.getId();
            if (!outbox.existsByDedupKey(key)) {
                notifications.notifyUser(account.getId(), account.getEmail(), "CONVENTION_ALERTE", "Signature de convention attendue",
                        "Une convention reste à signer pour un stage prévu le " + start + ".", key);
            }
        }
    }
}
