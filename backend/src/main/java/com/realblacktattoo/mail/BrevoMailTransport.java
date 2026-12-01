package com.realblacktattoo.mail;

import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

record BrevoMailTransport(RestClient client, String from, String replyTo) implements MailTransport {
    @Override
    public void send(String recipient, String subject, String body) {
        try {
            client.post()
                    .uri("/v3/smtp/email")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "sender", Map.of("name", "RealBlack Tattoo", "email", from),
                            "replyTo", Map.of("email", replyTo),
                            "to", List.of(Map.of("email", recipient)),
                            "subject", subject,
                            "textContent", body))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            throw new MailSendException("Brevo respondió HTTP " + exception.getStatusCode().value());
        } catch (RestClientException exception) {
            throw new MailSendException("No se pudo contactar con Brevo.");
        }
    }
}
