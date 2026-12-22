package ma.ensa.stageensa.notifications;

import java.util.List;
import ma.ensa.stageensa.common.ClockProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Job asynchrone d'envoi des e-mails depuis l'outbox transactionnelle (RG44).
 * Une panne SMTP journalise l'échec sans jamais annuler la transaction métier d'origine.
 */
@Component
public class OutboxMailDispatcherJob {

    private static final Logger log = LoggerFactory.getLogger(OutboxMailDispatcherJob.class);

    private final NotificationOutboxRepository outboxRepository;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final ClockProvider clockProvider;
    private final boolean mailEnabled;
    private final String mailFrom;

    public OutboxMailDispatcherJob(
            NotificationOutboxRepository outboxRepository,
            ObjectProvider<JavaMailSender> mailSenderProvider,
            ClockProvider clockProvider,
            @Value("${stageensa.mail.enabled:false}") boolean mailEnabled,
            @Value("${stageensa.mail.from:no-reply@stageensa.local}") String mailFrom) {
        this.outboxRepository = outboxRepository;
        this.mailSenderProvider = mailSenderProvider;
        this.clockProvider = clockProvider;
        this.mailEnabled = mailEnabled;
        this.mailFrom = mailFrom;
    }

    @Scheduled(fixedDelay = 30000)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void dispatchPendingEmails() {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (!mailEnabled || sender == null) {
            return;
        }
        List<NotificationOutbox> pending = outboxRepository
                .findTop20ByStatutOrderByCreatedAtAscIdAsc(NotificationOutbox.StatutOutbox.EN_ATTENTE);
        for (NotificationOutbox item : pending) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(mailFrom);
                msg.setTo(item.getDestinataireEmail());
                msg.setSubject(item.getSujet());
                msg.setText(item.getCorps());
                sender.send(msg);
                item.setStatut(NotificationOutbox.StatutOutbox.ENVOYEE);
                item.setSentAt(clockProvider.now());
            } catch (Exception ex) {
                item.setTentatives(item.getTentatives() + 1);
                item.setLastError(ex.getClass().getSimpleName());
                if (item.getTentatives() >= 5) {
                    item.setStatut(NotificationOutbox.StatutOutbox.ECHEC);
                }
                log.warn("Échec d'envoi e-mail outbox id={} ({})", item.getId(), ex.getClass().getSimpleName());
            }
            outboxRepository.save(item);
        }
    }
}
