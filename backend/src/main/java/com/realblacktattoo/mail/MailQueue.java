package com.realblacktattoo.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MailQueue {
    private final JdbcTemplate jdbc;
    private final MailTransport transport;
    private final boolean enabled;
    public MailQueue(JdbcTemplate jdbc, MailTransport transport,
            @Value("${app.mail.enabled}") boolean enabled) {
        this.jdbc = jdbc;
        this.transport = transport;
        this.enabled = enabled;
        if (!enabled) org.slf4j.LoggerFactory.getLogger(MailQueue.class).warn(
                "Envío de correo desactivado. Los mensajes quedan en email_outbox.");
    }
    public void enqueue(String recipient, String subject, String body) {
        jdbc.update("INSERT INTO email_outbox (recipient, subject, body) VALUES (?, ?, ?)", recipient, subject, body);
    }
    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void deliver() {
        if (!enabled) return;
        var rows = jdbc.queryForList("SELECT * FROM email_outbox WHERE sent_at IS NULL AND next_attempt <= CURRENT_TIMESTAMP ORDER BY id LIMIT 20 FOR UPDATE SKIP LOCKED");
        for (var row : rows) {
            try {
                transport.send((String) row.get("recipient"), (String) row.get("subject"), (String) row.get("body"));
                jdbc.update("UPDATE email_outbox SET sent_at = CURRENT_TIMESTAMP, body = '' WHERE id = ?", row.get("id"));
            } catch (MailException exception) {
                int failures = ((Number) row.get("attempts")).intValue() + 1;
                int retrySeconds = failures >= 10 ? 300 : 5;
                jdbc.update("UPDATE email_outbox SET attempts = attempts + 1, next_attempt = clock_timestamp() + (? * INTERVAL '1 second') WHERE id = ?",
                        retrySeconds, row.get("id"));
                Throwable cause = exception;
                while (cause.getCause() != null && cause.getCause() != cause) cause = cause.getCause();
                // Solo nombres de clase: no registrar credenciales ni el contenido del correo.
                org.slf4j.LoggerFactory.getLogger(MailQueue.class).warn(
                        "Fallo de envío para mensaje {}: {} (causa: {})", row.get("id"),
                        exception.getClass().getSimpleName(), cause.getClass().getSimpleName());
            }
        }
    }
}
