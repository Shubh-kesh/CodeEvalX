package com.codeevalx.health;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Answers one question: can we execute a statement against PostgreSQL right now?
 *
 * We use JdbcTemplate rather than an ORM on purpose. There is nothing to map yet, and
 * `SELECT 1` is the smallest possible proof that a connection reaches the database.
 *
 * Why "DOWN" instead of throwing? A health endpoint reports state. If it threw, the UI
 * could not distinguish "API is fine but DB is down" from "API is down" — and that
 * distinction is exactly what the panel is for.
 */
@Service
public class DatabaseHealthService {

    private static final Logger log = LoggerFactory.getLogger(DatabaseHealthService.class);

    private final JdbcTemplate jdbcTemplate;

    // Constructor injection: Spring sees this constructor and supplies the JdbcTemplate.
    // No field injection, no hidden lookups, easy to construct in a test.
    public DatabaseHealthService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate; // injected by Spring Boot
    }

    public String status() {
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return "UP";
        } catch (DataAccessException ex) {
            // Warn, not error: an unreachable database is an expected operational state,
            // and we do not want to spam error logs on every poll.
            log.warn("Database health check failed: {}", ex.getMostSpecificCause().getMessage());
            return "DOWN";
        }
    }
}
