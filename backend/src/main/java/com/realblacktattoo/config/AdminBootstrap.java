package com.realblacktattoo.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final String username;
    private final String password;

    public AdminBootstrap(JdbcTemplate jdbc, PasswordEncoder encoder,
                          @Value("${app.bootstrap.username}") String username,
                          @Value("${app.bootstrap.password}") String password) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.username = username.trim();
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (password.isEmpty()) {
            return;
        }
        if (username.isEmpty() || username.length() > 100 || password.isBlank()
                || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Revisa BOOTSTRAP_ADMIN_USERNAME y BOOTSTRAP_ADMIN_PASSWORD.");
        }

        jdbc.execute("LOCK TABLE users IN SHARE ROW EXCLUSIVE MODE");
        if (Boolean.FALSE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM users WHERE role = 'admin')", Boolean.class))) {
            jdbc.update("INSERT INTO users (username, password, role) VALUES (?, ?, 'admin')",
                    username, encoder.encode(password));
        }
    }
}
