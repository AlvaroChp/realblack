package com.realblacktattoo.web;
import com.realblacktattoo.mail.MailQueue;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class PasswordResetControllerTest {
    JdbcTemplate jdbc = mock(JdbcTemplate.class);
    PasswordEncoder encoder = mock(PasswordEncoder.class);
    MailQueue mail = mock(MailQueue.class);
    PasswordResetController controller = new PasswordResetController(jdbc, encoder, mail, "https://example.com", "recovery@example.com");
    @Test void unknownAccountDoesNotSendMail() {
        assertTrue(controller.request(new PasswordResetController.Start("unknown")).containsKey("message"));
        verifyNoInteractions(mail);
    }
    @Test void resetLinkGoesToFixedRecoveryMailbox() {
        when(jdbc.queryForList(contains("SELECT id, username"), eq("manager")))
            .thenReturn(List.of(Map.of("id", 2L, "username", "manager")));
        controller.request(new PasswordResetController.Start("manager"));
        verify(mail).enqueue(eq("recovery@example.com"), contains("manager"), contains("https://example.com/admin/login#reset="));
        verify(jdbc).update(contains("INSERT INTO password_resets"), eq(2L), matches("[a-f0-9]{64}"));
    }
    @Test void cooldownPreventsDuplicateEmail() {
        when(jdbc.queryForList(contains("SELECT id, username"), eq("admin")))
            .thenReturn(List.of(Map.of("id", 1L, "username", "admin")));
        when(jdbc.queryForList(contains("SELECT user_id"), eq(1L))).thenReturn(List.of(Map.of("user_id", 1L)));
        controller.request(new PasswordResetController.Start("admin"));
        verifyNoInteractions(mail);
    }
    @Test void invalidOrConsumedTokenCannotChangePassword() {
        assertThrows(ResponseStatusException.class, () -> controller.confirm(new PasswordResetController.Finish("invalid", "a-long-password")));
        verifyNoInteractions(encoder, mail);
    }
    @Test void successfulResetHashesPasswordConsumesTokenAndNotifies() {
        when(jdbc.queryForList(contains("SELECT r.user_id"), anyString()))
            .thenReturn(List.of(Map.of("user_id", 1L, "username", "admin")));
        when(encoder.encode("a-long-password")).thenReturn("bcrypt-hash");
        controller.confirm(new PasswordResetController.Finish("valid", "a-long-password"));
        verify(jdbc).update("UPDATE users SET password = ? WHERE id = ?", "bcrypt-hash", 1L);
        verify(jdbc).update("DELETE FROM password_resets WHERE user_id = ?", 1L);
        verify(mail).enqueue(eq("recovery@example.com"), contains("Contraseña cambiada"), contains("admin"));
    }
}
