package com.realblacktattoo.mail;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import java.util.List;
import java.util.Map;
import static org.mockito.Mockito.*;

class MailQueueTest {
    JdbcTemplate jdbc = mock(JdbcTemplate.class);
    JavaMailSender sender = mock(JavaMailSender.class);
    MailQueue queue = new MailQueue(jdbc, sender, true, "studio@example.com", "studio@example.com");
    static final String QUERY = "SELECT * FROM email_outbox WHERE sent_at IS NULL AND next_attempt <= CURRENT_TIMESTAMP ORDER BY id LIMIT 20 FOR UPDATE SKIP LOCKED";
    void pending() { pending(0); }
    void pending(int attempts) {
        when(jdbc.queryForList(QUERY)).thenReturn(List.of(Map.of(
            "id", 1L, "attempts", attempts, "recipient", "client@example.com", "subject", "Solicitud recibida", "body", "Contactaremos contigo")));
    }
    @Test void compatibleQuerySendsAndClearsMessage() {
        pending();
        queue.deliver();
        verify(sender).send(any(SimpleMailMessage.class));
        verify(jdbc).update("UPDATE email_outbox SET sent_at = CURRENT_TIMESTAMP, body = '' WHERE id = ?", 1L);
    }
    @Test void smtpFailureSchedulesRetry() {
        pending();
        doThrow(new MailSendException("SMTP unavailable")).when(sender).send(any(SimpleMailMessage.class));
        queue.deliver();
        verify(jdbc).update("UPDATE email_outbox SET attempts = attempts + 1, next_attempt = clock_timestamp() + (? * INTERVAL '1 second') WHERE id = ?", 5, 1L);
    }
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {9, 10, 25})
    void tenthAndLaterFailuresRetryAfterFiveMinutes(int previousFailures) {
        pending(previousFailures);
        doThrow(new MailSendException("SMTP unavailable")).when(sender).send(any(SimpleMailMessage.class));
        queue.deliver();
        verify(jdbc).update("UPDATE email_outbox SET attempts = attempts + 1, next_attempt = clock_timestamp() + (? * INTERVAL '1 second') WHERE id = ?", 300, 1L);
    }
    @Test void disabledDeliveryDoesNotAccessDatabaseOrSmtp() {
        new MailQueue(jdbc, sender, false, "", "").deliver();
        verifyNoInteractions(jdbc, sender);
    }
}
