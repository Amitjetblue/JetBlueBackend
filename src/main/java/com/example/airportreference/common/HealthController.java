package com.example.airportreference.common;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Provides a public health route that checks both API responsiveness and
 * database connectivity.
 */
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {
    private final JdbcTemplate jdbcTemplate;

    /**
     * Creates the health controller with the application's JDBC access.
     *
     * @param jdbcTemplate used to run a lightweight database check
     */
    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Executes a simple database query and reports both statuses as up.
     *
     * @return API and database health values
     */
    @GetMapping
    public HealthResponse health() {
        jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        return new HealthResponse("UP", "UP");
    }

    /**
     * Health response fields returned by {@code GET /api/v1/health}.
     *
     * @param status API status
     * @param database database connectivity status
     */
    public record HealthResponse(String status, String database) {
    }
}
