package com.realblacktattoo.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.client.RestClient;

@Configuration
class MailTransportConfig {
    @Bean
    MailTransport mailTransport(JavaMailSender smtp, RestClient.Builder builder,
            @Value("${app.mail.enabled}") boolean enabled,
            @Value("${app.mail.transport}") String transport,
            @Value("${app.mail.from}") String from,
            @Value("${app.mail.reply-to}") String replyTo,
            @Value("${app.mail.brevo-api-key}") String apiKey) {
        if (enabled && from.isBlank()) {
            throw new IllegalStateException("MAIL_FROM es obligatorio con el correo activado.");
        }
        return switch (transport) {
            case "smtp" -> (recipient, subject, body) -> {
                var message = new SimpleMailMessage();
                message.setFrom(from);
                message.setReplyTo(replyTo);
                message.setTo(recipient);
                message.setSubject(subject);
                message.setText(body);
                smtp.send(message);
            };
            case "brevo" -> {
                if (enabled && apiKey.isBlank()) {
                    throw new IllegalStateException("BREVO_API_KEY es obligatorio para enviar por Brevo.");
                }
                var factory = new SimpleClientHttpRequestFactory();
                factory.setConnectTimeout(5000);
                factory.setReadTimeout(5000);
                yield new BrevoMailTransport(builder.requestFactory(factory)
                        .baseUrl("https://api.brevo.com")
                        .defaultHeader("api-key", apiKey)
                        .build(), from, replyTo);
            }
            default -> throw new IllegalArgumentException("MAIL_TRANSPORT debe ser smtp o brevo.");
        };
    }
}
