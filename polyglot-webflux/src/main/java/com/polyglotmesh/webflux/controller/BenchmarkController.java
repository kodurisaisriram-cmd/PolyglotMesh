package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.config.PolyglotEngineProperties;
import com.polyglotmesh.webflux.dto.BenchmarkRequestDto;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.dto.ConcurrentBenchmarkResponseDto;
import com.polyglotmesh.webflux.service.BenchmarkService;
import com.polyglotmesh.webflux.service.ReactiveBenchmarkService;
import com.polyglotmesh.webflux.service.ReflectiveBenchmarkEngineGateway;
import com.polyglotmesh.webflux.service.ReflectiveConcurrentBenchmarkGateway;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reactive REST Controller exposing GraalVM vs. simulated REST benchmarks,
 * bounded parallel concurrency benchmarks, and engine integration diagnostics.
 */
@RestController
public class BenchmarkController {

    private static final Logger log = LoggerFactory.getLogger(BenchmarkController.class);

    private final BenchmarkService benchmarkService;
    private final PolyglotEngineProperties properties;
    private final boolean virtualThreadsEnabled;

    @Autowired
    public BenchmarkController(
            BenchmarkService benchmarkService,
            PolyglotEngineProperties properties,
            @Value("${spring.threads.virtual.enabled:false}") boolean virtualThreadsEnabled) {
        this.benchmarkService = benchmarkService;
        this.properties = properties;
        this.virtualThreadsEnabled = virtualThreadsEnabled;
    }

    /**
     * Convenience constructor preserving Day 1 unit test compatibility.
     */
    public BenchmarkController(BenchmarkService benchmarkService) {
        this(benchmarkService, new PolyglotEngineProperties(), false);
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
     * Executes bounded parallel Python and JavaScript workloads to verify non-blocking
     * WebFlux behavior and throughput under concurrent load.
     */
    @PostMapping({"/api/v1/benchmark/concurrency", "/api/benchmark/concurrency"})
    public Mono<ResponseEntity<ConcurrentBenchmarkResponseDto>> runConcurrencyBenchmark(
            @RequestParam(name = "tasks", required = false) Integer tasks) {
        int requestedTasks = tasks != null ? tasks : properties.getDefaultConcurrencyTasks();
        log.info("Received concurrency benchmark request for tasks={}", requestedTasks);
        return benchmarkService.runConcurrencyBenchmark(requestedTasks)
                .map(ResponseEntity::ok);
    }

    /**
     * Diagnostic endpoint reporting engine benchmark and concurrency integration status.
     */
    @GetMapping({"/api/v1/benchmark/status", "/api/benchmark/status"})
    public Mono<ResponseEntity<Map<String, Object>>> getBenchmarkStatus() {
        boolean benchmarkAvailable = benchmarkService.isBenchmarkEngineAvailable();
        boolean concurrentAvailable = benchmarkService.isConcurrentBenchmarkEngineAvailable();

        Map<String, Object> status = new LinkedHashMap<>();
        status.put("benchmarkEngineAvailable", benchmarkAvailable);
        status.put("requiredEngineClass", ReflectiveBenchmarkEngineGateway.BENCHMARK_SERVICE_CLASS);
        status.put("integrationState", benchmarkAvailable ? "INTEGRATED" : "PENDING_MERGE");
        status.put("concurrentBenchmarkEngineAvailable", concurrentAvailable);
        status.put("requiredConcurrentEngineClass",
                ReflectiveConcurrentBenchmarkGateway.CONCURRENT_BENCHMARK_SERVICE_CLASS);
        status.put("concurrentExecutionMode", concurrentAvailable
                ? ReflectiveConcurrentBenchmarkGateway.SOURCE_ENGINE_SERVICE
                : ReactiveBenchmarkService.SOURCE_WEBFLUX_BOUNDED_EXECUTOR);
        status.put("defaultConcurrencyTasks", properties.getDefaultConcurrencyTasks());
        status.put("minConcurrencyTasks", properties.getMinConcurrencyTasks());
        status.put("maxConcurrencyTasks", properties.getMaxConcurrencyTasks());
        status.put("virtualThreadsEnabled", virtualThreadsEnabled);
        status.put("sourceBranch", "develop");
        status.put("mockRestBaselineNote", "mockRestTimeMs simulates network + JSON serialization overhead and is not a live REST server measurement");
        status.put("reactiveBridge", "Mono.fromCallable + Schedulers.newBoundedElastic");
        return Mono.just(ResponseEntity.ok(status));
    }
}
