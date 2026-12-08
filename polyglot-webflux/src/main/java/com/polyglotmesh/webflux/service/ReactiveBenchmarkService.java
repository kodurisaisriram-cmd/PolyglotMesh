package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.dto.BenchmarkRequestDto;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.exception.EngineUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

/**
 * Reactive benchmark service delegating synchronous GraalVM benchmark calls
 * to a dedicated bounded elastic worker scheduler via {@code Mono.fromCallable}.
 */
@Service
public class ReactiveBenchmarkService implements BenchmarkService {

    private static final Logger log = LoggerFactory.getLogger(ReactiveBenchmarkService.class);

    private final BenchmarkEngineGateway benchmarkEngineGateway;
    private final LanguageService languageService;
    private final Scheduler benchmarkScheduler;

    public ReactiveBenchmarkService(
            BenchmarkEngineGateway benchmarkEngineGateway,
            LanguageService languageService,
            @Qualifier("polyglotBenchmarkScheduler") Scheduler benchmarkScheduler) {
        this.benchmarkEngineGateway = benchmarkEngineGateway;
        this.languageService = languageService;
        this.benchmarkScheduler = benchmarkScheduler;
    }

    @Override
    public boolean isBenchmarkEngineAvailable() {
        return benchmarkEngineGateway.isAvailable();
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
}
