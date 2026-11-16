package com.realblacktattoo.web;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.realblacktattoo.mail.MailQueue;
import com.realblacktattoo.persistence.CollectionRepository;
import com.realblacktattoo.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class AppointmentEmailTest {
    ObjectMapper mapper = new ObjectMapper();
    CollectionRepository repo = mock(CollectionRepository.class);
    MailQueue mail = mock(MailQueue.class);
    ApiController controller = new ApiController(repo, mapper, mock(PasswordEncoder.class), mock(JwtService.class), mail);
    ObjectNode request() {
        var body = mapper.createObjectNode();
        for (String field : new String[]{"name", "phone", "style", "bodyPart", "size", "idea"}) body.put(field, "test");
        body.put("email", "cliente@example.com");
        return body;
    }
    @Test void receiptGoesToClientAndDoesNotConfirmAppointment() {
        var body = request();
        var created = body.deepCopy().put("id", 42L);
        when(repo.create(eq("requests"), any())).thenReturn(created);
        assertEquals(201, controller.createRequest(body).getStatusCode().value());
        verify(repo).create(eq("appointments"), argThat(a -> a.path("status").asText().equals("pendiente")));
        verify(mail).enqueue(eq("cliente@example.com"), contains("solicitud"), contains("todavía están pendientes de confirmar"));
    }
    @Test void invalidEmailIsRejectedBeforeSaving() {
        var body = request().put("email", "invalid\r\nBcc: other@example.com");
        assertEquals(400, controller.createRequest(body).getStatusCode().value());
        verifyNoInteractions(repo, mail);
    }
}
