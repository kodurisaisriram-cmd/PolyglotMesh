package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.config.PolyglotEngineProperties;
import com.polyglotmesh.webflux.dto.BenchmarkRequestDto;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.dto.ConcurrentBenchmarkResponseDto;
import com.polyglotmesh.webflux.dto.ExecutionRequestDto;
import com.polyglotmesh.webflux.dto.ExecutionResponseDto;
import com.polyglotmesh.webflux.exception.EngineUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Reactive benchmark service delegating synchronous GraalVM benchmark and concurrency
 * workloads to dedicated bounded worker schedulers so Netty event loops are never blocked.
 */
@Service
public class ReactiveBenchmarkService implements BenchmarkService {

    private static final Logger log = LoggerFactory.getLogger(ReactiveBenchmarkService.class);
    public static final String SOURCE_WEBFLUX_BOUNDED_EXECUTOR = "WEBFLUX_BOUNDED_EXECUTOR";

    private final BenchmarkEngineGateway benchmarkEngineGateway;
    private final ConcurrentBenchmarkGateway concurrentBenchmarkGateway;
    private final ExecutionService executionService;
    private final LanguageService languageService;
    private final PolyglotEngineProperties properties;
    private final Scheduler benchmarkScheduler;
    private final Semaphore concurrencyRunPermits;

    @Autowired
    public ReactiveBenchmarkService(
            BenchmarkEngineGateway benchmarkEngineGateway,
            ConcurrentBenchmarkGateway concurrentBenchmarkGateway,
            ExecutionService executionService,
            LanguageService languageService,
            PolyglotEngineProperties properties,
            @Qualifier("polyglotBenchmarkScheduler") Scheduler benchmarkScheduler) {
        this.benchmarkEngineGateway = benchmarkEngineGateway;
        this.concurrentBenchmarkGateway = concurrentBenchmarkGateway;
        this.executionService = executionService;
        this.languageService = languageService;
        this.properties = properties;
        this.benchmarkScheduler = benchmarkScheduler;
        this.concurrencyRunPermits = new Semaphore(Math.max(1, properties.getMaxConcurrentBenchmarks()));
    }

    /**
     * Convenience constructor preserving compatibility with Day 1 unit tests.
     */
    public ReactiveBenchmarkService(
            BenchmarkEngineGateway benchmarkEngineGateway,
            LanguageService languageService,
            Scheduler benchmarkScheduler) {
        this(
                benchmarkEngineGateway,
                new NoOpConcurrentBenchmarkGateway(),
                null,
                languageService,
                new PolyglotEngineProperties(),
                benchmarkScheduler
        );
    }

    @Override
    public boolean isBenchmarkEngineAvailable() {
        return benchmarkEngineGateway.isAvailable();
    }

    @Override
    public boolean isConcurrentBenchmarkEngineAvailable() {
        return concurrentBenchmarkGateway.isEngineServiceAvailable();
    }

    @Override
    public Mono<BenchmarkResponseDto> runBenchmark(BenchmarkRequestDto requestDto) {
        if (requestDto == null) {
            return Mono.error(new IllegalArgumentException("Benchmark request cannot be null"));
        }

        if (!benchmarkEngineGateway.isAvailable()) {
            log.warn("Benchmark execution rejected: PolyglotBenchmarkService is pending merge into develop.");
            return Mono.error(new EngineUnavailableException(
                    "GraalVM PolyglotBenchmarkService is not available in the current 'develop' build. " +
                    "Integration is blocked until 'com.polyglotmesh.service.PolyglotBenchmarkService' " +
                    "is merged from 'feature/backend-graalvm' into 'develop'."));
        }

        String canonicalLanguage = languageService.normalize(requestDto.getLanguage());
        String engineLanguageId = languageService.toEngineLanguageId(requestDto.getLanguage());
        String code = requestDto.getCode();

        return Mono.fromCallable(() -> {
                    ReactorThreadGuard.assertOffloadedFromNonBlockingThread("benchmark");
                    log.debug("Running benchmark for '{}' (engineId: '{}') on worker thread [{}]",
                            canonicalLanguage, engineLanguageId, Thread.currentThread().getName());
                    BenchmarkResponseDto engineResult = benchmarkEngineGateway.benchmark(engineLanguageId, code);
                    if (engineResult == null) {
                        return new BenchmarkResponseDto(
                                canonicalLanguage,
                                false,
                                0L,
                                0L,
                                0.0,
                                0L,
                                "",
                                "No response received from benchmark gateway"
                        );
                    }
                    return new BenchmarkResponseDto(
                            canonicalLanguage,
                            engineResult.isSuccess(),
                            engineResult.getPolyglotTimeMs(),
                            engineResult.getMockRestTimeMs(),
                            engineResult.getSpeedupRatio(),
                            engineResult.getLatencySavedMs(),
                            engineResult.getOutput() != null ? engineResult.getOutput() : "",
                            engineResult.getError()
                    );
                })
                .subscribeOn(benchmarkScheduler)
                .doOnCancel(() -> log.warn("Benchmark request for language '{}' cancelled by downstream subscriber", canonicalLanguage));
    }

    @Override
    public Mono<ConcurrentBenchmarkResponseDto> runConcurrencyBenchmark(int tasks) {
        int minTasks = properties.getMinConcurrencyTasks();
        int maxTasks = properties.getMaxConcurrencyTasks();
        if (tasks < minTasks || tasks > maxTasks) {
            return Mono.error(new IllegalArgumentException(
                    String.format("Parameter 'tasks' must be between %d and %d (received: %d)",
                            minTasks, maxTasks, tasks)));
        }

        return Mono.defer(() -> {
            if (!concurrencyRunPermits.tryAcquire()) {
                log.warn("Concurrent benchmark rejected: maximum active suites ({}) reached",
                        properties.getMaxConcurrentBenchmarks());
                return Mono.error(new RejectedExecutionException(
                        "Concurrent benchmark capacity reached. Please retry after active tests complete."));
            }

            Mono<ConcurrentBenchmarkResponseDto> pipeline = concurrentBenchmarkGateway.isEngineServiceAvailable()
                    ? executeViaEngineConcurrencyService(tasks)
                    : executeViaBoundedWebFluxExecutor(tasks);

            return pipeline.doFinally(signalType -> concurrencyRunPermits.release());
        });
    }

    private Mono<ConcurrentBenchmarkResponseDto> executeViaEngineConcurrencyService(int tasks) {
        return Mono.fromCallable(() -> {
                    ReactorThreadGuard.assertOffloadedFromNonBlockingThread("concurrency-benchmark");
                    log.info("Running {} parallel tasks via ConcurrentBenchmarkService on thread [{}]",
                            tasks, Thread.currentThread().getName());
                    return concurrentBenchmarkGateway.runConcurrencyTest(tasks);
                })
                .subscribeOn(benchmarkScheduler);
    }

    private Mono<ConcurrentBenchmarkResponseDto> executeViaBoundedWebFluxExecutor(int tasks) {
        if (executionService == null || !executionService.isEngineAvailable()) {
            return Mono.error(new EngineUnavailableException(
                    "GraalVM PolyglotExecutionService is unavailable for concurrent execution."));
        }

        int boundedConcurrency = Math.max(1, Math.min(tasks, properties.getThreadPoolSize()));
        long timeoutMs = Math.min(properties.getMaxTimeoutMs(),
                Math.max(properties.getMinTimeoutMs(), properties.getConcurrencyTaskTimeoutMs()));
        long startNanos = System.nanoTime();

        log.info("Running {} parallel Python/JS tasks via bounded WebFlux executor (maxConcurrency={})",
                tasks, boundedConcurrency);

        return Flux.range(1, tasks)
                .flatMap(taskId -> executionService.execute(buildTaskRequest(taskId, timeoutMs))
                        .onErrorResume(ex -> Mono.just(
                                ExecutionResponseDto.failure("unknown", ex.getMessage(), 0L))),
                        boundedConcurrency)
                .collectList()
                .map(results -> {
                    long wallClockMs = Math.max(1L,
                            TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
                    int successCount = 0;
                    int failureCount = 0;
                    long totalLatencyMs = 0L;

                    for (ExecutionResponseDto res : results) {
                        totalLatencyMs += Math.max(0L, res.getExecutionTimeMs());
                        if (res.isSuccess()) {
                            successCount++;
                        } else {
                            failureCount++;
                        }
                    }

                    double avgLatencyMs = results.isEmpty()
                            ? 0.0
                            : roundToOneDecimal((double) totalLatencyMs / results.size());
                    double requestsPerSecond = roundToOneDecimal(
                            (double) tasks / (wallClockMs / 1000.0));

                    return new ConcurrentBenchmarkResponseDto(
                            tasks,
                            successCount,
                            failureCount,
                            wallClockMs,
                            avgLatencyMs,
                            requestsPerSecond,
                            SOURCE_WEBFLUX_BOUNDED_EXECUTOR
                    );
                });
    }

    private ExecutionRequestDto buildTaskRequest(int id, long timeoutMs) {
        if (id % 2 == 0) {
            String pythonCode = "x = " + id + " * 15\nprint(f'Python Task #" + id + " Result: {x}')";
            return new ExecutionRequestDto("python", pythonCode, timeoutMs);
        }
        String jsCode = "const res = " + id + " * 20; console.log('JS Task #" + id + " Result: ' + res);";
        return new ExecutionRequestDto("js", jsCode, timeoutMs);
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static final class NoOpConcurrentBenchmarkGateway implements ConcurrentBenchmarkGateway {
        @Override
        public boolean isEngineServiceAvailable() {
            return false;
        }

        @Override
        public ConcurrentBenchmarkResponseDto runConcurrencyTest(int tasks) {
            throw new EngineUnavailableException("ConcurrentBenchmarkService is not configured.");
        }
    }
}
