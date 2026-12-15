package com.polyglotmesh.webflux.service;

import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.exception.EngineUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Classpath bridge for {@code com.polyglotmesh.service.PolyglotBenchmarkService}.
 *
 * <p>Allows {@code polyglot-webflux} to compile and start cleanly against {@code develop}
 * even while {@code PolyglotBenchmarkService} and {@code BenchmarkResponse} remain unmerged
 * on {@code feature/backend-graalvm}. Once merged into {@code develop}, this bridge
 * automatically discovers and invokes the engine benchmark implementation without duplicating engine logic.
 */
public class ReflectiveBenchmarkEngineGateway implements BenchmarkEngineGateway {

    private static final Logger log = LoggerFactory.getLogger(ReflectiveBenchmarkEngineGateway.class);

    public static final String BENCHMARK_SERVICE_CLASS = "com.polyglotmesh.service.PolyglotBenchmarkService";
    private static final String BENCHMARK_RESPONSE_CLASS = "com.polyglotmesh.model.BenchmarkResponse";

    private final Object benchmarkServiceInstance;
    private final Method benchmarkMethod;
    private final boolean available;

    public ReflectiveBenchmarkEngineGateway(PolyglotExecutionService executionService) {
        Object instance = null;
        Method method = null;
        boolean resolved = false;

        try {
            Class<?> serviceClass = Class.forName(BENCHMARK_SERVICE_CLASS);
            Class.forName(BENCHMARK_RESPONSE_CLASS);

            instance = instantiateService(serviceClass, executionService);
            method = serviceClass.getMethod("benchmark", String.class, String.class);
            resolved = true;
            log.info("Successfully linked GraalVM PolyglotBenchmarkService into WebFlux benchmark gateway.");
        } catch (ClassNotFoundException ex) {
            log.warn("GraalVM benchmark service ({}) is not present in current develop polyglot-engine artifact. " +
                    "Benchmark execution will report PENDING_MERGE until merged from feature/backend-graalvm.",
                    BENCHMARK_SERVICE_CLASS);
        } catch (Exception ex) {
            log.error("Failed to initialize PolyglotBenchmarkService bridge: {}", ex.getMessage(), ex);
        }

        this.benchmarkServiceInstance = instance;
        this.benchmarkMethod = method;
        this.available = resolved;
    }

    private Object instantiateService(Class<?> serviceClass, PolyglotExecutionService executionService) throws Exception {
        if (executionService != null) {
            try {
                Constructor<?> injectedCtor = serviceClass.getConstructor(PolyglotExecutionService.class);
                return injectedCtor.newInstance(executionService);
            } catch (NoSuchMethodException ignored) {
                // Fall back to no-arg constructor provided by PolyglotBenchmarkService
            }
        }
        return serviceClass.getDeclaredConstructor().newInstance();
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    @Override
    public BenchmarkResponseDto benchmark(String engineLanguageId, String code) {
        if (!available) {
            throw new EngineUnavailableException(
                    "GraalVM PolyglotBenchmarkService is not available in the current 'develop' build. " +
                    "Integration is blocked until 'com.polyglotmesh.service.PolyglotBenchmarkService' " +
                    "is merged from 'feature/backend-graalvm' into 'develop'.");
        }

        try {
            Object rawResponse = benchmarkMethod.invoke(benchmarkServiceInstance, engineLanguageId, code);
            if (rawResponse == null) {
                return new BenchmarkResponseDto(engineLanguageId, false, 0L, 0L, 0.0, 0L, "",
                        "No response received from PolyglotBenchmarkService");
            }

            Class<?> responseClass = rawResponse.getClass();
            String language = (String) responseClass.getMethod("getLanguage").invoke(rawResponse);
            boolean success = (boolean) responseClass.getMethod("isSuccess").invoke(rawResponse);
            long polyglotTimeMs = (long) responseClass.getMethod("getPolyglotTimeMs").invoke(rawResponse);
            long mockRestTimeMs = (long) responseClass.getMethod("getMockRestTimeMs").invoke(rawResponse);
            double speedupRatio = (double) responseClass.getMethod("getSpeedupRatio").invoke(rawResponse);
            long latencySavedMs = (long) responseClass.getMethod("getLatencySavedMs").invoke(rawResponse);
            String output = (String) responseClass.getMethod("getOutput").invoke(rawResponse);
            String error = (String) responseClass.getMethod("getError").invoke(rawResponse);

            return new BenchmarkResponseDto(
                    language,
                    success,
                    polyglotTimeMs,
                    mockRestTimeMs,
                    speedupRatio,
                    latencySavedMs,
                    output != null ? output : "",
                    error
            );
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to invoke PolyglotBenchmarkService.benchmark: " + ex.getMessage(), ex);
        }
    }
}
