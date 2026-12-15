package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.dto.StartupMetricsResponse;
import com.polyglotmesh.webflux.service.StartupMetricsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Reactive REST Controller exposing runtime identification, startup duration,
 * and live application uptime metrics.
 */
@RestController
public class MetricsController {

    private static final Logger log = LoggerFactory.getLogger(MetricsController.class);

    private final StartupMetricsService startupMetricsService;

    public MetricsController(StartupMetricsService startupMetricsService) {
        this.startupMetricsService = startupMetricsService;
    }

    /**
     * Returns startup readiness metrics and live JVM/Native runtime uptime.
     * Supports both versioned (/api/v1/metrics/startup) and canonical (/api/metrics/startup) paths.
     */
    @GetMapping({"/api/v1/metrics/startup", "/api/metrics/startup"})
    public Mono<ResponseEntity<StartupMetricsResponse>> getStartupMetrics() {
        log.debug("Received request for application startup and runtime metrics");
        return Mono.fromSupplier(startupMetricsService::getStartupMetrics)
                .map(ResponseEntity::ok);
    }
}
