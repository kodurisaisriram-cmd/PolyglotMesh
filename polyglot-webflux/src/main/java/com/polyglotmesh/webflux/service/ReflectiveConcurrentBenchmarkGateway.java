package com.polyglotmesh.webflux.service;

import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.webflux.dto.ConcurrentBenchmarkResponseDto;
import com.polyglotmesh.webflux.exception.EngineUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Classpath bridge for {@code com.polyglotmesh.service.ConcurrentBenchmarkService}.
 *
 * <p>Binds the verified constructor {@code ConcurrentBenchmarkService(PolyglotExecutionService)}
 * and method {@code runConcurrencyTest(int)} when present on {@code develop}, without
 * breaking compilation while {@code feature/backend-graalvm} remains unmerged.
 */
public class ReflectiveConcurrentBenchmarkGateway implements ConcurrentBenchmarkGateway {

    private static final Logger log = LoggerFactory.getLogger(ReflectiveConcurrentBenchmarkGateway.class);

    public static final String CONCURRENT_BENCHMARK_SERVICE_CLASS =
            "com.polyglotmesh.service.ConcurrentBenchmarkService";
    private static final String CONCURRENT_BENCHMARK_RESULT_CLASS =
            "com.polyglotmesh.model.ConcurrentBenchmarkResult";
    public static final String SOURCE_ENGINE_SERVICE = "ENGINE_CONCURRENT_BENCHMARK_SERVICE";

    private final Object serviceInstance;
    private final Method runConcurrencyMethod;
    private final boolean available;

    public ReflectiveConcurrentBenchmarkGateway(PolyglotExecutionService executionService) {
        Object instance = null;
        Method method = null;
        boolean resolved = false;

        try {
            Class<?> serviceClass = Class.forName(CONCURRENT_BENCHMARK_SERVICE_CLASS);
            Class.forName(CONCURRENT_BENCHMARK_RESULT_CLASS);

            Constructor<?> constructor = serviceClass.getConstructor(PolyglotExecutionService.class);
            instance = constructor.newInstance(executionService);
            method = serviceClass.getMethod("runConcurrencyTest", int.class);
            resolved = true;
            log.info("Successfully linked GraalVM ConcurrentBenchmarkService into WebFlux gateway.");
        } catch (ClassNotFoundException ex) {
            log.warn("GraalVM concurrency service ({}) is not present in current develop polyglot-engine artifact. " +
                    "WebFlux will use bounded reactive execution fallback over PolyglotExecutionService until merged.",
                    CONCURRENT_BENCHMARK_SERVICE_CLASS);
        } catch (Exception ex) {
            log.error("Failed to initialize ConcurrentBenchmarkService bridge: {}", ex.getMessage(), ex);
        }

        this.serviceInstance = instance;
        this.runConcurrencyMethod = method;
        this.available = resolved;
    }

    @Override
    public boolean isEngineServiceAvailable() {
        return available;
    }

    @Override
    public ConcurrentBenchmarkResponseDto runConcurrencyTest(int tasks) {
        if (!available) {
            throw new EngineUnavailableException(
                    "GraalVM ConcurrentBenchmarkService is not present in the current 'develop' build.");
        }

        try {
            Object rawResult = runConcurrencyMethod.invoke(serviceInstance, tasks);
            if (rawResult == null) {
                throw new IllegalStateException("ConcurrentBenchmarkService.runConcurrencyTest returned null");
            }

            Class<?> resultClass = rawResult.getClass();
            int totalRequests = (int) resultClass.getMethod("getTotalRequests").invoke(rawResult);
            int successfulRequests = (int) resultClass.getMethod("getSuccessfulRequests").invoke(rawResult);
            int failedRequests = (int) resultClass.getMethod("getFailedRequests").invoke(rawResult);
            long totalWallClockTimeMs = (long) resultClass.getMethod("getTotalWallClockTimeMs").invoke(rawResult);
            double averageLatencyMs = (double) resultClass.getMethod("getAverageLatencyMs").invoke(rawResult);
            double requestsPerSecond = (double) resultClass.getMethod("getRequestsPerSecond").invoke(rawResult);

            return new ConcurrentBenchmarkResponseDto(
                    totalRequests,
                    successfulRequests,
                    failedRequests,
                    totalWallClockTimeMs,
                    averageLatencyMs,
                    requestsPerSecond,
                    SOURCE_ENGINE_SERVICE
            );
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to invoke ConcurrentBenchmarkService.runConcurrencyTest: " + ex.getMessage(), ex);
        }
    }
}
