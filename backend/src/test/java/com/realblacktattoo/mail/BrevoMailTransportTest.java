package com.realblacktattoo.mail;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailSendException;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class BrevoMailTransportTest {
    private static final String ENDPOINT = "https://api.brevo.com/v3/smtp/email";
    private final RestClient.Builder builder = RestClient.builder()
            .baseUrl("https://api.brevo.com").defaultHeader("api-key", "test-key");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final BrevoMailTransport transport = new BrevoMailTransport(
            builder.build(), "sender@example.com", "reply@example.com");

    @Test
    void sendsPlainTextThroughTheBrevoApi() {
        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "test-key"))
                .andExpect(jsonPath("$.sender.email").value("sender@example.com"))
                .andExpect(jsonPath("$.replyTo.email").value("reply@example.com"))
                .andExpect(jsonPath("$.to[0].email").value("client@example.com"))
                .andExpect(jsonPath("$.subject").value("Confirmación"))
                .andExpect(jsonPath("$.textContent").value("Solicitud recibida"))
                .andRespond(withStatus(HttpStatus.CREATED));
        transport.send("client@example.com", "Confirmación", "Solicitud recibida");
        server.verify();
    }

    @Test
    void apiRejectionCanBeRetriedByTheQueue() {
        server.expect(requestTo(ENDPOINT)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        assertThrows(MailSendException.class, () -> transport.send("client@example.com", "Asunto", "Cuerpo"));
        server.verify();
    }
}
