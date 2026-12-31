package com.engteach.system;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system")
public final class ReadinessController {

    private final JdbcTemplate jdbcTemplate;

    public ReadinessController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/readiness")
    public Readiness readiness() {
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return new Readiness("READY", "READY");
        } catch (RuntimeException exception) {
            return new Readiness("READY", "NOT_READY");
        }
    }

    public record Readiness(String application, String database) {}
}
