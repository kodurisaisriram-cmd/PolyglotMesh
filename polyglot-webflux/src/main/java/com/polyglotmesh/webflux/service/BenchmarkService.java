package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.dto.BenchmarkRequestDto;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.dto.ConcurrentBenchmarkResponseDto;
import reactor.core.publisher.Mono;

/**
 * Reactive service contract for executing polyglot vs. simulated REST benchmarks
 * and parallel multi-language concurrency tests without blocking Netty event-loop threads.
 */
public interface BenchmarkService {

    /**
     * Runs a polyglot benchmark request asynchronously on a bounded worker scheduler.
     *
     * @param requestDto validated benchmark request containing language and code
     * @return Mono emitting BenchmarkResponseDto upon completion
     */
    Mono<BenchmarkResponseDto> runBenchmark(BenchmarkRequestDto requestDto);

    /**
     * Checks whether the underlying {@code PolyglotBenchmarkService} is integrated and available.
     */
    boolean isBenchmarkEngineAvailable();

    /**
     * Runs a bounded parallel workload of mixed Python and JavaScript executions.
     *
     * @param tasks validated task count within configured resource limits
     * @return Mono emitting ConcurrentBenchmarkResponseDto upon completion
     */
    Mono<ConcurrentBenchmarkResponseDto> runConcurrencyBenchmark(int tasks);

    /**
     * Checks whether {@code ConcurrentBenchmarkService} from {@code polyglot-engine} is available.
     */
    boolean isConcurrentBenchmarkEngineAvailable();
}
