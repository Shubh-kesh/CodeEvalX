package com.codeevalx.health;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP adapter for the health check.
 *
 * A controller's job is narrow: map a request to a method, call the service, return a
 * response. No SQL, no business rules — that keeps it readable and testable.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final DatabaseHealthService databaseHealthService; // injected by Spring Boot
    private final String version; // injected from application.properties

    public HealthController(
            DatabaseHealthService databaseHealthService,
            @Value("${info.app.version}") String version) {
        this.databaseHealthService = databaseHealthService;
        this.version = version;
    }

    /**
     * GET /api/health -> 200 with a status report.
     *
     * Note: this returns 200 even when the database is DOWN, because the *report* was
     * delivered successfully. `/actuator/health` is the endpoint that uses 503 semantics
     * for load balancers.
     */
    @GetMapping
    public HealthResponse health() {
        return new HealthResponse("UP", databaseHealthService.status(), version);
    }
}
