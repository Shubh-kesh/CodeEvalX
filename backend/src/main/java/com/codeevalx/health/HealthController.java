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

    private final String version;

    public HealthController(@Value("${info.app.version}") String version) {
        this.version = version;
    }

    /**
     * GET /api/health -> 200 with a status report.
     *
     * Later milestones extend this to report the database too. Reporting "healthy" is
     * different from *being* healthy: the report itself was delivered, hence 200.
     */
    @GetMapping
    public HealthResponse health() {
        return new HealthResponse("UP", version);
    }
}
