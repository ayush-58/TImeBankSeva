package com.timebankseva.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {
    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Integer one = jdbc.queryForObject("SELECT 1", Integer.class);
        return Map.of("status", "UP", "database", one != null && one == 1 ? "CONNECTED" : "UNKNOWN");
    }

    @GetMapping("/public/summary")
    public Map<String, Object> publicSummary() {
        Long members = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        Long completed = jdbc.queryForObject("SELECT COUNT(*) FROM help_requests WHERE status = 'COMPLETED'", Long.class);
        return Map.of(
                "members", members != null ? members : 0,
                "completedExchanges", completed != null ? completed : 0
        );
    }
}
