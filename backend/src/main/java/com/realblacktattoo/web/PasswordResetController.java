package com.realblacktattoo.web;

import com.realblacktattoo.mail.MailQueue;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

@RestController
@RequestMapping("/api/auth/password")
public class PasswordResetController {
    private final String recipient;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final MailQueue mail;
    private final String frontend;
    public PasswordResetController(JdbcTemplate jdbc, PasswordEncoder encoder, MailQueue mail,
            @Value("${app.frontend-url}") String frontend,
            @Value("${app.mail.recovery-to}") String recipient) {
        this.jdbc = jdbc; this.encoder = encoder; this.mail = mail; this.frontend = frontend.replaceFirst("/+$", "");
        this.recipient = recipient;
    }
    public record Start(@NotBlank @Size(max=100) String username) {}
    public record Finish(@NotBlank @Size(max=100) String token,
                         @NotBlank @Size(min=12, max=72) String password) {}

    @PostMapping("/request")
    @Transactional
    public Map<String, String> request(@Valid @RequestBody Start body) {
        // Lock the account to serialize concurrent requests and enforce the cooldown.
        var users = jdbc.queryForList("SELECT id, username FROM users WHERE username = ? AND role IN ('admin','manager') FOR UPDATE", body.username());
        if (!users.isEmpty()) {
            var user = users.get(0);
            var recent = jdbc.queryForList("SELECT user_id FROM password_resets WHERE user_id = ? AND requested_at > CURRENT_TIMESTAMP - INTERVAL '5 minutes'", user.get("id"));
            if (recent.isEmpty()) {
                byte[] bytes = new byte[32]; new SecureRandom().nextBytes(bytes);
                String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                jdbc.update("DELETE FROM password_resets WHERE user_id = ?", user.get("id"));
                jdbc.update("INSERT INTO password_resets (user_id, token_hash, expires_at, requested_at) VALUES (?, ?, CURRENT_TIMESTAMP + INTERVAL '30 minutes', CURRENT_TIMESTAMP)", user.get("id"), hash(token));
                mail.enqueue(recipient, "RealBlack Tattoo · Recuperar contraseña de " + user.get("username"),
                    "Se ha solicitado cambiar la contraseña de " + user.get("username") +
                    ". Abre este enlace para elegir una nueva contraseña (válido durante 30 minutos y de un solo uso):\n\n" +
                    frontend + "/admin/login#reset=" + token +
                    "\n\nSi no lo has solicitado, ignora este correo. Tu contraseña no ha cambiado.");
            }
        }
        return Map.of("message", "Si la cuenta existe, recibirás el enlace en el correo de recuperación configurado.");
    }

    @PostMapping("/confirm")
    @Transactional
    public Map<String, String> confirm(@Valid @RequestBody Finish body) {
        if (body.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña supera 72 bytes.");
        var rows = jdbc.queryForList("SELECT r.user_id, u.username FROM password_resets r JOIN users u ON u.id = r.user_id WHERE r.token_hash = ? AND r.expires_at > CURRENT_TIMESTAMP AND u.role IN ('admin','manager') FOR UPDATE", hash(body.token()));
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El enlace no es válido o ha caducado.");
        var user = rows.get(0);
        jdbc.update("UPDATE users SET password = ? WHERE id = ?", encoder.encode(body.password()), user.get("user_id"));
        jdbc.update("DELETE FROM password_resets WHERE user_id = ?", user.get("user_id"));
        mail.enqueue(recipient, "RealBlack Tattoo · Contraseña cambiada", "La contraseña de " + user.get("username") + " se ha cambiado correctamente.");
        return Map.of("message", "Contraseña actualizada. Ya puedes iniciar sesión.");
    }
    static String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
