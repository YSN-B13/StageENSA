package ma.ensa.stageensa.notifications;

import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import ma.ensa.stageensa.common.ClockProvider;
import org.eclipse.angus.mail.smtp.SMTPSendFailedException;
import org.eclipse.angus.mail.util.MailConnectException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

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
    private final TransactionTemplate deliveryTransaction;
    private final boolean mailEnabled;
    private final String mailFrom;

    public OutboxMailDispatcherJob(
            NotificationOutboxRepository outboxRepository,
            ObjectProvider<JavaMailSender> mailSenderProvider,
            ClockProvider clockProvider,
            PlatformTransactionManager transactionManager,
            @Value("${stageensa.mail.enabled:false}") boolean mailEnabled,
            @Value("${stageensa.mail.from:no-reply@stageensa.local}") String mailFrom) {
        this.outboxRepository = outboxRepository;
        this.mailSenderProvider = mailSenderProvider;
        this.clockProvider = clockProvider;
        this.deliveryTransaction = new TransactionTemplate(transactionManager);
        this.deliveryTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.deliveryTransaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        this.mailEnabled = mailEnabled;
        this.mailFrom = mailFrom;
    }

    @Scheduled(fixedDelay = 30000)
    public void dispatchPendingEmails() {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (!mailEnabled || sender == null) {
            return;
        }
        var pending = outboxRepository.findPendingIds(NotificationOutbox.StatutOutbox.EN_ATTENTE, PageRequest.of(0, 20));
        for (Long id : pending) {
            // Recontrôler le statut après acquisition du verrou sur cette seule ligne.
            deliveryTransaction.executeWithoutResult(status -> outboxRepository.findForDispatch(id)
                    .filter(item -> item.getStatut() == NotificationOutbox.StatutOutbox.EN_ATTENTE)
                    .ifPresent(item -> deliver(sender, item)));
        }
    }

    private void deliver(JavaMailSender sender, NotificationOutbox item) {
        try {
            MimeMessage message = sender.createMimeMessage();
            var content = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
            content.setFrom(mailFrom);
            content.setTo(item.getDestinataireEmail());
            content.setSubject(item.getSujet());
            content.setText(item.getCorps());
            var createdAt = item.getCreatedAt();
            message.setHeader("Message-ID", "<outbox-" + item.getId() + "." + createdAt.getEpochSecond()
                    + "." + createdAt.getNano() + "@stageensa.local>");
            sender.send(message);
            item.setStatut(NotificationOutbox.StatutOutbox.ENVOYEE);
            item.setSentAt(clockProvider.now());
        } catch (Exception ex) {
            boolean uncertain = ex instanceof MailSendException failure && potentiallyDelivered(failure);
            item.recordSendFailure(ex.getClass().getSimpleName(), uncertain);
            if (item.getTentatives() >= 5) {
                item.setStatut(NotificationOutbox.StatutOutbox.ECHEC);
            }
            log.warn("Échec d'envoi e-mail outbox id={} tentative={} resultatIncertain={} ({})",
                    item.getId(), item.getTentatives(), uncertain, ex.getClass().getSimpleName());
        }
    }

    private boolean potentiallyDelivered(MailSendException failure) {
        Exception[] errors = failure.getMessageExceptions();
        if (errors.length == 0) {
            return !definitelyRejected(failure.getCause());
        }
        return Arrays.stream(errors).anyMatch(error -> !definitelyRejected(error));
    }

    private boolean definitelyRejected(Throwable error) {
        if (error instanceof MailConnectException) {
            return true;
        }
        return error instanceof SMTPSendFailedException smtp && smtp.getReturnCode() >= 400
                && smtp.getReturnCode() < 600 && !"QUIT".equalsIgnoreCase(smtp.getCommand());
    }
}
