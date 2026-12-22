package ma.ensa.stageensa.supervision;

import ma.ensa.stageensa.conventions.DraftConventionRepository;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ProgressReportReminderJob {
    private final DraftConventionRepository conventions;
    private final SupervisionService service;

    public ProgressReportReminderJob(DraftConventionRepository conventions, SupervisionService service) {
        this.conventions = conventions;
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${stageensa.reports.reminder-delay:PT5M}")
    public void run() {
        for (int page = 0; ; page++) {
            var ids = conventions.signedOpenYears(PageRequest.of(page, 100));
            for (Long id : ids) {
                try {
                    service.remind(id);
                } catch (RuntimeException ex) {
                    LoggerFactory.getLogger(getClass()).warn("Rappel de rapport différé pour la convention {}", id, ex);
                }
            }
            if (ids.size() < 100) return;
        }
    }
}
