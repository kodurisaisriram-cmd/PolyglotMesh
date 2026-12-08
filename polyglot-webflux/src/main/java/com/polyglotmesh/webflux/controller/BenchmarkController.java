package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.dto.BenchmarkRequestDto;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.service.BenchmarkService;
import com.polyglotmesh.webflux.service.ReflectiveBenchmarkEngineGateway;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Reactive REST Controller exposing GraalVM vs. simulated REST benchmark execution
 * and benchmark engine integration diagnostics.
 */
@RestController
public class BenchmarkController {

    private static final Logger log = LoggerFactory.getLogger(BenchmarkController.class);

    private final BenchmarkService benchmarkService;

    public BenchmarkController(BenchmarkService benchmarkService) {
        this.benchmarkService = benchmarkService;
    }

    /**
     * Benchmarks guest code execution in GraalVM against the engine's simulated REST baseline.
     * Supports both versioned (/api/v1/benchmark) and canonical (/api/benchmark) paths.
     */
    @PostMapping({"/api/v1/benchmark", "/api/benchmark"})
    public Mono<ResponseEntity<BenchmarkResponseDto>> runBenchmark(
            @Valid @RequestBody BenchmarkRequestDto requestDto) {
        log.info("Received benchmark request for language: '{}'", requestDto.getLanguage());
        return benchmarkService.runBenchmark(requestDto)
                .map(ResponseEntity::ok);
    }

    /**
     * Diagnostic endpoint reporting whether PolyglotBenchmarkService is available on the classpath.
     */
    @GetMapping({"/api/v1/benchmark/status", "/api/benchmark/status"})
    public Mono<ResponseEntity<Map<String, Object>>> getBenchmarkStatus() {
        boolean available = benchmarkService.isBenchmarkEngineAvailable();
        Map<String, Object> status = Map.of(
                "benchmarkEngineAvailable", available,
                "requiredEngineClass", ReflectiveBenchmarkEngineGateway.BENCHMARK_SERVICE_CLASS,
                "integrationState", available ? "INTEGRATED" : "PENDING_MERGE",
                "sourceBranch", "feature/backend-graalvm",
                "reactiveBridge", "Mono.fromCallable + Schedulers.newBoundedElastic"
        );
        return Mono.just(ResponseEntity.ok(status));
    }
}
