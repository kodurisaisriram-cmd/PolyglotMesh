package com.polyglotmesh.webflux.service;

import com.polyglotmesh.model.ExecutionRequest;
import com.polyglotmesh.model.ExecutionResponse;
import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.webflux.config.PolyglotEngineProperties;
import com.polyglotmesh.webflux.dto.ExecutionRequestDto;
import com.polyglotmesh.webflux.dto.ExecutionResponseDto;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

import java.util.Map;

/**
 * Reactive service integrating the GraalVM polyglot engine into Spring Boot WebFlux.
 *
 * Adheres to reactive non-blocking architecture by delegating blocking engine executions
 * to a dedicated, bounded elastic scheduler ("polyglot-worker") to protect Netty event-loop threads.
 */
@Service
@Primary
public class ReactiveExecutionService implements ExecutionService {

    private static final Logger log = LoggerFactory.getLogger(ReactiveExecutionService.class);

    private final PolyglotExecutionService engine;
    private final LanguageService languageService;
    private final PolyglotEngineProperties properties;
    private final Scheduler executionScheduler;
    private final com.polyglotmesh.service.StartupMetricsService engineStartupMetricsService;

    public ReactiveExecutionService(PolyglotExecutionService engine,
                                    LanguageService languageService,
                                    PolyglotEngineProperties properties) {
        this(engine, languageService, properties, null);
    }

    @Autowired
    public ReactiveExecutionService(PolyglotExecutionService engine,
                                    LanguageService languageService,
                                    PolyglotEngineProperties properties,
                                    @Nullable com.polyglotmesh.service.StartupMetricsService engineStartupMetricsService) {
        this.engine = engine;
        this.languageService = languageService;
        this.properties = properties;
        this.engineStartupMetricsService = engineStartupMetricsService;
        this.executionScheduler = Schedulers.newBoundedElastic(
                properties.getThreadPoolSize(),
                properties.getTaskQueueCapacity(),
                "polyglot-worker"
        );
        log.info("Initialized ReactiveExecutionService with bounded scheduler (threads: {}, queue: {})",
                properties.getThreadPoolSize(), properties.getTaskQueueCapacity());
    }

    @Override
    public boolean isEngineAvailable() {
        return this.engine != null;
    }

    @Override
    public Mono<ExecutionResponseDto> execute(ExecutionRequestDto requestDto) {
        long timeoutMs = requestDto.getTimeoutMs() != null
                ? requestDto.getTimeoutMs()
                : properties.getDefaultTimeoutMs();
        return executeInternal(
                requestDto.getLanguage(),
                requestDto.getCode(),
                requestDto.getContextData(),
                timeoutMs
        );
    }

    @Override
    public Mono<ExecutionResponseDto> executeWithData(String language, String code,
                                                        Map<String, Object> dataBindings, long timeoutMs) {
        long effectiveTimeout = timeoutMs > 0 ? timeoutMs : properties.getDefaultTimeoutMs();
        return executeInternal(language, code, dataBindings, effectiveTimeout);
    }

    private Mono<ExecutionResponseDto> executeInternal(String language, String code,
                                                       Map<String, Object> dataBindings, long timeoutMs) {
        String canonicalLanguage = languageService.normalize(language);
        String engineLanguageId = languageService.toEngineLanguageId(language);
        long startTime = System.currentTimeMillis();

        log.info("Submitting execution for language '{}' (engineId: '{}', timeout: {} ms, hasContextData: {}) to dedicated scheduler",
                canonicalLanguage, engineLanguageId, timeoutMs, dataBindings != null);

        return Mono.fromCallable(() -> {
                    ReactorThreadGuard.assertOffloadedFromNonBlockingThread("execute");
                    log.debug("Executing script on worker thread [{}]", Thread.currentThread().getName());
                    if (dataBindings != null) {
                        return engine.executeWithData(engineLanguageId, code, dataBindings, timeoutMs);
                    }
                    return engine.execute(new ExecutionRequest(engineLanguageId, code, timeoutMs));
                })
                .subscribeOn(executionScheduler)
                .map(response -> {
                    log.debug("Execution completed: success={}, time={} ms on thread [{}]",
                            response.isSuccess(), response.getExecutionTimeMs(), Thread.currentThread().getName());

                    if (response.isSuccess() && engineStartupMetricsService != null) {
                        engineStartupMetricsService.recordFirstExecution(response.getExecutionTimeMs());
                    }

                    String output = response.getOutput() != null ? response.getOutput() : "";
                    String formattedError = response.isSuccess()
                            ? null
                            : formatErrorMessage(response.getError(), timeoutMs);

                    return new ExecutionResponseDto(
                            response.isSuccess(),
                            canonicalLanguage,
                            output,
                            formattedError,
                            response.getExecutionTimeMs(),
                            dataBindings
                    );
                })
                .doOnCancel(() -> log.warn("Execution request for language '{}' was cancelled by downstream subscriber", canonicalLanguage))
                .onErrorResume(ex -> {
                    long elapsed = System.currentTimeMillis() - startTime;
                    log.error("Execution failed unexpectedly on worker thread: {}", ex.getMessage(), ex);
                    return Mono.just(new ExecutionResponseDto(
                            false,
                            canonicalLanguage,
                            "",
                            "Execution error: " + ex.getMessage(),
                            elapsed,
                            dataBindings
                    ));
                });
    }

    /**
     * Translates raw engine and polyglot exception messages into structured, client-friendly error strings.
     * Strips internal GraalVM source locations, removes host Java stack traces, and standardizes timeout messages.
     *
     * @param rawError  raw error string from PolyglotExecutionService
     * @param timeoutMs configured timeout duration in milliseconds
     * @return clean, user-friendly error message
     */
    public String formatErrorMessage(String rawError, long timeoutMs) {
        if (rawError == null || rawError.isBlank()) {
            return "Unknown execution error";
        }

        String trimmed = rawError.trim();

        // 1. Timeout error translation
        if (trimmed.contains("[TIMEOUT ERROR]") || trimmed.contains("time limit") || trimmed.contains("Forcefully aborted")) {
            return String.format("Execution timed out after %d ms", timeoutMs);
        }

        // 2. Syntax error formatting (e.g. "[Syntax Error] SyntaxError: invalid syntax (<string>, line 1)" -> "SyntaxError: invalid syntax (line 1)")
        if (trimmed.startsWith("[Syntax Error] ")) {
            String msg = trimmed.substring("[Syntax Error] ".length()).trim();
            return cleanSourceLocations(msg);
        }

        // 3. Runtime error formatting (e.g. "[Runtime Error] ZeroDivisionError: division by zero" -> "ZeroDivisionError: division by zero")
        if (trimmed.startsWith("[Runtime Error] ")) {
            String msg = trimmed.substring("[Runtime Error] ".length()).trim();
            return cleanSourceLocations(msg);
        }

        // 4. Security sandbox block formatting
        if (trimmed.startsWith("[SECURITY SANDBOX BLOCKED] ")) {
            return trimmed.substring("[SECURITY SANDBOX BLOCKED] ".length()).trim();
        }

        // 5. General execution error formatting
        if (trimmed.startsWith("[Execution Error] ")) {
            return cleanSourceLocations(trimmed.substring("[Execution Error] ".length()).trim());
        }

        if (trimmed.startsWith("[Internal Error] ")) {
            return cleanSourceLocations(trimmed.substring("[Internal Error] ".length()).trim());
        }

        return cleanSourceLocations(trimmed);
    }

    private String cleanSourceLocations(String message) {
        if (message == null) {
            return "";
        }
        return message
                .replace(" (<string>, line ", " (line ")
                .replace(" (<string>:", " (line ")
                .replace("<string>:", "")
                .trim();
    }

    @PreDestroy
    public void shutdown() {
        if (!executionScheduler.isDisposed()) {
            log.info("Shutting down dedicated GraalVM execution scheduler");
            executionScheduler.dispose();
        }
    }
}
