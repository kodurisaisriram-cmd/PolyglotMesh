package com.polyglotmesh.webflux.service;

import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.webflux.config.PolyglotEngineProperties;
import com.polyglotmesh.webflux.dto.BenchmarkRequestDto;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.exception.EngineUnavailableException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReactiveBenchmarkServiceTest {

    private LanguageService languageService;
    private Scheduler benchmarkScheduler;

    @BeforeEach
    void setUp() {
        languageService = new LanguageService(new PolyglotEngineProperties());
        benchmarkScheduler = Schedulers.newBoundedElastic(2, 10, "polyglot-benchmark-worker");
    }

    @AfterEach
    void tearDown() {
        if (!benchmarkScheduler.isDisposed()) {
            benchmarkScheduler.dispose();
        }
    }

    @Test
    @DisplayName("ReflectiveBenchmarkEngineGateway accurately reports PENDING_MERGE on current develop artifact")
    void testReflectiveGatewayDetectsMissingEngineBenchmarkClass() {
        ReflectiveBenchmarkEngineGateway gateway = new ReflectiveBenchmarkEngineGateway(new PolyglotExecutionService());

        assertFalse(gateway.isAvailable());
        assertThrows(EngineUnavailableException.class,
                () -> gateway.benchmark("python", "print('hello')"));
    }

    @Test
    @DisplayName("ReactiveBenchmarkService emits EngineUnavailableException when PolyglotBenchmarkService is unavailable")
    void testRunBenchmarkEmitsUnavailableWhenEngineMissing() {
        ReflectiveBenchmarkEngineGateway gateway = new ReflectiveBenchmarkEngineGateway(new PolyglotExecutionService());
        ReactiveBenchmarkService service = new ReactiveBenchmarkService(gateway, languageService, benchmarkScheduler);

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
}
