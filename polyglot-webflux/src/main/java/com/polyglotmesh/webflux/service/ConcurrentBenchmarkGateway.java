package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.dto.ConcurrentBenchmarkResponseDto;

/**
 * Gateway isolating WebFlux reactive orchestration from {@code polyglot-engine}'s
 * {@code ConcurrentBenchmarkService} until concurrency benchmark classes are merged into {@code develop}.
 */
public interface ConcurrentBenchmarkGateway {

    /**
     * Checks whether {@code com.polyglotmesh.service.ConcurrentBenchmarkService}
     * is available on the application classpath.
     */
    boolean isEngineServiceAvailable();

    /**
     * Executes {@code ConcurrentBenchmarkService.runConcurrencyTest(tasks)} synchronously
     * when the engine class is present.
     *
     * @param tasks validated number of parallel Python/JS tasks
     * @return concurrency benchmark response
     */
    ConcurrentBenchmarkResponseDto runConcurrencyTest(int tasks);
}
