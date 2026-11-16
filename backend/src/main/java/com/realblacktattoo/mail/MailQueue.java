package com.realblacktattoo.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MailQueue {
    private final JdbcTemplate jdbc;
    private final JavaMailSender sender;
    private final boolean enabled;
    private final String from;
    private final String replyTo;
    public MailQueue(JdbcTemplate jdbc, JavaMailSender sender,
            @Value("${app.mail.enabled}") boolean enabled,
            @Value("${app.mail.from}") String from,
            @Value("${app.mail.reply-to}") String replyTo) {
        this.jdbc = jdbc; this.sender = sender; this.enabled = enabled;
        this.from = from; this.replyTo = replyTo;
        if (!enabled) org.slf4j.LoggerFactory.getLogger(MailQueue.class).warn(
                "Envío de correo desactivado: configura SMTP_PASSWORD y MAIL_ENABLED=true. Los mensajes quedan en email_outbox.");
        if (enabled && from.isBlank()) throw new IllegalStateException("MAIL_FROM es obligatorio");
    }
    public void enqueue(String recipient, String subject, String body) {
        jdbc.update("INSERT INTO email_outbox (recipient, subject, body) VALUES (?, ?, ?)", recipient, subject, body);
    }
    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void deliver() {
        if (!enabled) return;
        // FOR UPDATE serializa los trabajadores y también funciona en MariaDB 10.4.
        var rows = jdbc.queryForList("SELECT * FROM email_outbox WHERE sent_at IS NULL AND next_attempt <= CURRENT_TIMESTAMP ORDER BY id LIMIT 20 FOR UPDATE");
        for (var row : rows) {
            try {
                var message = new SimpleMailMessage();
                message.setFrom(from); message.setReplyTo(replyTo);
                message.setTo((String) row.get("recipient"));
                message.setSubject((String) row.get("subject")); message.setText((String) row.get("body"));
                sender.send(message);
                jdbc.update("UPDATE email_outbox SET sent_at = CURRENT_TIMESTAMP, body = '' WHERE id = ?", row.get("id"));
            } catch (org.springframework.mail.MailException exception) {
                int failures = ((Number) row.get("attempts")).intValue() + 1;
                int retrySeconds = failures >= 10 ? 300 : 5;
                jdbc.update("UPDATE email_outbox SET attempts = attempts + 1, next_attempt = TIMESTAMPADD(SECOND, ?, CURRENT_TIMESTAMP) WHERE id = ?",
                        retrySeconds, row.get("id"));
                Throwable cause = exception;
                while (cause.getCause() != null && cause.getCause() != cause) cause = cause.getCause();
                // Solo nombres de clase: no registrar credenciales ni el contenido del correo.
                org.slf4j.LoggerFactory.getLogger(MailQueue.class).warn(
                        "Fallo SMTP para mensaje {}: {} (causa: {})", row.get("id"),
                        exception.getClass().getSimpleName(), cause.getClass().getSimpleName());
            }
        }
    }
}
