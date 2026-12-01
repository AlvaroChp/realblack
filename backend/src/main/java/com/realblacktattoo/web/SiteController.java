package com.realblacktattoo.web;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
public class SiteController {
    private final JdbcTemplate jdbc;

    public SiteController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping({"/inicio", "/artistas", "/artistas/{id}", "/portfolio", "/portfolio/{id}",
            "/servicios", "/contacto", "/solicitar-cita", "/gracias",
            "/aviso-legal", "/privacidad", "/cookies", "/admin", "/admin/{section}"})
    public String angularRoute() {
        return "forward:/index.html";
    }

    @GetMapping("/api/health")
    @ResponseBody
    public Map<String, String> health() {
        jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM users)", Boolean.class);
        return Map.of("status", "ok");
    }
}
