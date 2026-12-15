package com.polyglotmesh.webflux.service;

import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.webflux.config.PolyglotEngineProperties;
import com.polyglotmesh.webflux.dto.BenchmarkRequestDto;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.dto.ConcurrentBenchmarkResponseDto;
import com.polyglotmesh.webflux.dto.ExecutionRequestDto;
import com.polyglotmesh.webflux.dto.ExecutionResponseDto;
import com.polyglotmesh.webflux.exception.EngineUnavailableException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReactiveBenchmarkServiceTest {

    private LanguageService languageService;
    private PolyglotEngineProperties properties;
    private Scheduler benchmarkScheduler;

    @BeforeEach
    void setUp() {
        properties = new PolyglotEngineProperties();
        languageService = new LanguageService(properties);
        benchmarkScheduler = Schedulers.newBoundedElastic(4, 20, "polyglot-benchmark-worker");
    }

    @AfterEach
    void tearDown() {
        if (!benchmarkScheduler.isDisposed()) {
            benchmarkScheduler.dispose();
        }
    }

    @Test
    @DisplayName("ReflectiveBenchmarkEngineGateway links and invokes merged PolyglotBenchmarkService")
    void testReflectiveGatewayLinksMergedEngineBenchmarkClass() {
        ReflectiveBenchmarkEngineGateway gateway = new ReflectiveBenchmarkEngineGateway(new PolyglotExecutionService());

        assertTrue(gateway.isAvailable());
        BenchmarkResponseDto result = gateway.benchmark("js", "console.log(10 + 20);");
        assertTrue(result.isSuccess());
        assertEquals("30", result.getOutput());
        assertTrue(result.getPolyglotTimeMs() >= 1);
        assertTrue(result.getMockRestTimeMs() > result.getPolyglotTimeMs());
    }

    @Test
    @DisplayName("ReflectiveConcurrentBenchmarkGateway links merged ConcurrentBenchmarkService")
    void testReflectiveConcurrentGatewayLinksMergedEngineClass() {
        ReflectiveConcurrentBenchmarkGateway gateway =
                new ReflectiveConcurrentBenchmarkGateway(new PolyglotExecutionService());

        assertTrue(gateway.isEngineServiceAvailable());
        ConcurrentBenchmarkResponseDto result = gateway.runConcurrencyTest(2);
        assertEquals(2, result.getTotalRequests());
        assertEquals(2, result.getSuccessfulRequests());
        assertEquals(ReflectiveConcurrentBenchmarkGateway.SOURCE_ENGINE_SERVICE, result.getExecutionSource());
    }

    @Test
    @DisplayName("ReactiveBenchmarkService emits EngineUnavailableException when benchmark gateway is unavailable")
    void testRunBenchmarkEmitsUnavailableWhenEngineMissing() {
        BenchmarkEngineGateway unavailableGateway = new BenchmarkEngineGateway() {
            @Override
            public boolean isAvailable() {
                return false;
            }

            @Override
            public BenchmarkResponseDto benchmark(String engineLanguageId, String code) {
                throw new EngineUnavailableException("Unavailable");
            }
        };
        ReactiveBenchmarkService service =
                new ReactiveBenchmarkService(unavailableGateway, languageService, benchmarkScheduler);

        assertFalse(service.isBenchmarkEngineAvailable());

        StepVerifier.create(service.runBenchmark(new BenchmarkRequestDto("python", "print('hi')")))
                .expectError(EngineUnavailableException.class)
                .verify();
    }

    @Test
    @DisplayName("ReactiveBenchmarkService offloads benchmark execution to bounded worker thread and normalizes language")
    void testRunBenchmarkUsesBoundedWorkerThreadAndNormalizesAlias() {
        AtomicReference<String> executedThread = new AtomicReference<>();
        AtomicReference<String> capturedEngineLanguage = new AtomicReference<>();

        BenchmarkEngineGateway stubGateway = new BenchmarkEngineGateway() {
            @Override
            public boolean isAvailable() {
                return true;
            }

            @Override
            public BenchmarkResponseDto benchmark(String engineLanguageId, String code) {
                executedThread.set(Thread.currentThread().getName());
                capturedEngineLanguage.set(engineLanguageId);
                return new BenchmarkResponseDto(
                        engineLanguageId,
                        true,
                        4L,
                        24L,
                        6.0,
                        20L,
                        "42",
                        null
                );
            }
        };

        ReactiveBenchmarkService service = new ReactiveBenchmarkService(stubGateway, languageService, benchmarkScheduler);

        StepVerifier.create(service.runBenchmark(new BenchmarkRequestDto("js", "console.log(42);")))
                .assertNext(res -> {
                    assertTrue(res.isSuccess());
                    assertEquals("javascript", res.getLanguage());
                    assertEquals(4L, res.getPolyglotTimeMs());
                    assertEquals(24L, res.getMockRestTimeMs());
                    assertEquals(6.0, res.getSpeedupRatio());
                    assertEquals(20L, res.getLatencySavedMs());
                    assertEquals("42", res.getOutput());
                })
                .verifyComplete();

        assertEquals("js", capturedEngineLanguage.get());
        assertTrue(executedThread.get().startsWith("polyglot-benchmark-worker-"),
                "Expected execution on polyglot-benchmark-worker thread, got: " + executedThread.get());
    }

    @Test
    @DisplayName("runConcurrencyBenchmark validates min and max task bounds")
    void testRunConcurrencyBenchmarkValidatesBounds() {
        ReactiveBenchmarkService service = new ReactiveBenchmarkService(
                new ReflectiveBenchmarkEngineGateway(new PolyglotExecutionService()),
                languageService,
                benchmarkScheduler
        );

        StepVerifier.create(service.runConcurrencyBenchmark(0))
                .expectError(IllegalArgumentException.class)
                .verify();

        StepVerifier.create(service.runConcurrencyBenchmark(-5))
                .expectError(IllegalArgumentException.class)
                .verify();

        StepVerifier.create(service.runConcurrencyBenchmark(51))
                .expectError(IllegalArgumentException.class)
                .verify();
    }

    @Test
    @DisplayName("runConcurrencyBenchmark offloads engine ConcurrentBenchmarkService away from non-blocking threads")
    void testRunConcurrencyDelegatesToEngineOffNonBlockingThread() {
        AtomicReference<String> workerThreadName = new AtomicReference<>();

        ConcurrentBenchmarkGateway engineStub = new ConcurrentBenchmarkGateway() {
            @Override
            public boolean isEngineServiceAvailable() {
                return true;
            }

            @Override
            public ConcurrentBenchmarkResponseDto runConcurrencyTest(int tasks) {
                workerThreadName.set(Thread.currentThread().getName());
                assertFalse(Schedulers.isInNonBlockingThread());
                return new ConcurrentBenchmarkResponseDto(
                        tasks,
                        tasks,
                        0,
                        45L,
                        12.0,
                        222.2,
                        ReflectiveConcurrentBenchmarkGateway.SOURCE_ENGINE_SERVICE
                );
            }
        };

        ReactiveBenchmarkService service = new ReactiveBenchmarkService(
                new ReflectiveBenchmarkEngineGateway(new PolyglotExecutionService()),
                engineStub,
                null,
                languageService,
                properties,
                benchmarkScheduler
        );

        StepVerifier.create(
                        service.runConcurrencyBenchmark(10)
                                .subscribeOn(Schedulers.parallel())
                )
                .assertNext(result -> {
                    assertEquals(10, result.getTotalRequests());
                    assertEquals(10, result.getSuccessfulRequests());
                    assertEquals(0, result.getFailedRequests());
                    assertEquals(222.2, result.getRequestsPerSecond());
                    assertEquals(ReflectiveConcurrentBenchmarkGateway.SOURCE_ENGINE_SERVICE,
                            result.getExecutionSource());
                })
                .verifyComplete();

        assertTrue(workerThreadName.get().startsWith("polyglot-benchmark-worker-"));
    }

    @Test
    @DisplayName("runConcurrencyBenchmark aggregates parallel fallback results and limits concurrent suites")
    void testRunConcurrencyFallbackAndPermitSaturation() throws InterruptedException {
        PolyglotEngineProperties tightProps = new PolyglotEngineProperties();
        tightProps.setMaxConcurrentBenchmarks(1);
        tightProps.setThreadPoolSize(4);

        CountDownLatch startedLatch = new CountDownLatch(1);
        CountDownLatch releaseLatch = new CountDownLatch(1);

        ExecutionService blockingStub = new ExecutionService() {
            @Override
            public Mono<ExecutionResponseDto> execute(ExecutionRequestDto requestDto) {
                return Mono.fromCallable(() -> {
                            startedLatch.countDown();
                            releaseLatch.await(5, TimeUnit.SECONDS);
                            boolean fail = requestDto.getCode().contains("#3");
                            return fail
                                    ? ExecutionResponseDto.failure(requestDto.getLanguage(), "Simulated error", 8L)
                                    : ExecutionResponseDto.success(requestDto.getLanguage(), "ok", 10L);
                        })
                        .subscribeOn(benchmarkScheduler);
            }

            @Override
            public boolean isEngineAvailable() {
                return true;
            }
        };

        ConcurrentBenchmarkGateway unavailableEngineGateway = new ConcurrentBenchmarkGateway() {
            @Override
            public boolean isEngineServiceAvailable() {
                return false;
            }

            @Override
            public ConcurrentBenchmarkResponseDto runConcurrencyTest(int tasks) {
                throw new EngineUnavailableException("Unavailable");
            }
        };

        ReactiveBenchmarkService service = new ReactiveBenchmarkService(
                new ReflectiveBenchmarkEngineGateway(new PolyglotExecutionService()),
                unavailableEngineGateway,
                blockingStub,
                languageService,
                tightProps,
                benchmarkScheduler
        );

        var firstRunFuture = service.runConcurrencyBenchmark(4).toFuture();
        assertTrue(startedLatch.await(5, TimeUnit.SECONDS));

        // Second concurrent run while maxConcurrentBenchmarks=1 is occupied must fail fast with RejectedExecutionException
        StepVerifier.create(service.runConcurrencyBenchmark(4))
                .expectError(RejectedExecutionException.class)
                .verify();

        releaseLatch.countDown();
        ConcurrentBenchmarkResponseDto firstResult = firstRunFuture.join();
        assertEquals(4, firstResult.getTotalRequests());
        assertEquals(3, firstResult.getSuccessfulRequests());
        assertEquals(1, firstResult.getFailedRequests());
        assertEquals(ReactiveBenchmarkService.SOURCE_WEBFLUX_BOUNDED_EXECUTOR, firstResult.getExecutionSource());
        assertTrue(firstResult.getRequestsPerSecond() > 0.0);
    }
}
