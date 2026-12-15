package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;

/**
 * Gateway isolating WebFlux reactive orchestration from {@code polyglot-engine}'s
 * {@code PolyglotBenchmarkService} until benchmark engine classes are merged into {@code develop}.
 */
public interface BenchmarkEngineGateway {

    /**
     * Checks whether {@code com.polyglotmesh.service.PolyglotBenchmarkService}
     * is available and initialized on the application classpath.
     */
    boolean isAvailable();

    /**
     * Executes a synchronous GraalVM benchmark call for the specified engine language ID.
     *
     * @param engineLanguageId normalized engine language identifier ("python" or "js")
     * @param code             guest language snippet to benchmark
     * @return benchmark metrics returned by the engine
     */
    BenchmarkResponseDto benchmark(String engineLanguageId, String code);
}
