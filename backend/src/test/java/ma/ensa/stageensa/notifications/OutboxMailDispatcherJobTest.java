package ma.ensa.stageensa.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import ma.ensa.stageensa.common.ClockProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

class OutboxMailDispatcherJobTest {

    @Test
    void retryUsesSameMessageIdAfterServerReceivesDataWithoutAcknowledgingIt() throws Exception {
        try (var server = new ServerSocket(0, 8, InetAddress.getLoopbackAddress());
                var executor = Executors.newSingleThreadExecutor()) {
            var outbox = mock(NotificationOutboxRepository.class);
            var clock = mock(ClockProvider.class);
            var now = Instant.parse("2026-12-29T13:16:25.370806Z");
            when(clock.now()).thenReturn(now);
            var item = new NotificationOutbox("TEST_SMTP_1", "recipient@example.test", "Sujet", "Corps", now);
            ReflectionTestUtils.setField(item, "id", 477L);
            when(outbox.findPendingIds(NotificationOutbox.StatutOutbox.EN_ATTENTE, PageRequest.of(0, 20)))
                    .thenReturn(List.of(477L));
            when(outbox.findForDispatch(477L)).thenReturn(Optional.of(item));

            var sender = new JavaMailSenderImpl();
            sender.setHost(InetAddress.getLoopbackAddress().getHostAddress());
            sender.setPort(server.getLocalPort());
            sender.getJavaMailProperties().setProperty("mail.smtp.connectiontimeout", "1000");
            sender.getJavaMailProperties().setProperty("mail.smtp.timeout", "300");
            sender.getJavaMailProperties().setProperty("mail.smtp.writetimeout", "1000");
            @SuppressWarnings("unchecked")
            ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
            when(provider.getIfAvailable()).thenReturn(sender);
            var transactions = mock(PlatformTransactionManager.class);
            when(transactions.getTransaction(any())).thenAnswer(call -> new SimpleTransactionStatus());
            var job = new OutboxMailDispatcherJob(outbox, provider, clock, transactions, true, "sender@example.test");

            server.setSoTimeout(4_000);
            var firstDelivery = executor.submit(() -> receive(server, false));
            job.dispatchPendingEmails();
            assertEquals(NotificationOutbox.StatutOutbox.EN_ATTENTE, item.getStatut());
            assertEquals(1, item.getTentatives());
            assertEquals("SMTP_RESULTAT_INCERTAIN", ReflectionTestUtils.getField(item, "lastError"));
            String firstId = firstDelivery.get(5, TimeUnit.SECONDS);

            var secondDelivery = executor.submit(() -> receive(server, true));
            job.dispatchPendingEmails();
            assertEquals(NotificationOutbox.StatutOutbox.ENVOYEE, item.getStatut());
            assertEquals("SMTP_RESULTAT_INCERTAIN", ReflectionTestUtils.getField(item, "lastError"));
            job.dispatchPendingEmails();

            assertEquals(firstId, secondDelivery.get(5, TimeUnit.SECONDS));
        }
    }

    private String receive(ServerSocket server, boolean acknowledge) throws Exception {
        try (Socket socket = server.accept();
                var input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
                var output = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.US_ASCII))) {
            socket.setSoTimeout(2_000);
            reply(output, "220 stageensa.test");
            String line;
            while ((line = input.readLine()) != null && !line.equals("DATA")) {
                reply(output, "250 OK");
            }
            assertEquals("DATA", line);
            reply(output, "354 End with a dot");
            String messageId = null;
            while ((line = input.readLine()) != null && !line.equals(".")) {
                if (line.regionMatches(true, 0, "Message-ID:", 0, "Message-ID:".length())) {
                    messageId = line.substring("Message-ID:".length()).strip();
                }
            }
            assertEquals(".", line);
            assertNotNull(messageId);
            if (acknowledge) {
                reply(output, "250 Queued");
                if ("QUIT".equals(input.readLine())) {
                    reply(output, "221 Bye");
                }
            } else {
                Thread.sleep(500);
            }
            return messageId;
        }
    }

    private void reply(BufferedWriter output, String response) throws Exception {
        output.write(response + "\r\n");
        output.flush();
    }
}
