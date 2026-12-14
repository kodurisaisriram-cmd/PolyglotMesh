package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.dto.ExecutionRequestDto;
import com.polyglotmesh.webflux.dto.ExecutionResponseDto;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Service contract for reactive code execution across supported polyglot runtimes.
 */
public interface ExecutionService {

    /**
     * Executes the given code snippet asynchronously without blocking Netty event loops.
     *
     * @param requestDto validated request containing language, code, and timeout
     * @return Mono emitting ExecutionResponseDto upon completion
     */
    Mono<ExecutionResponseDto> execute(ExecutionRequestDto requestDto);

    /**
     * Checks if the underlying GraalVM polyglot execution engine is currently loaded and available.
     *
     * @return true if engine is available on the classpath, false otherwise
     */
    boolean isEngineAvailable();

    /**
     * Executes the given code snippet with zero-serialization in-memory Java Map bindings
     * exposed to the guest runtime as 'contextData'.
     *
     * @param language     supported language name or alias
     * @param code         guest script code
     * @param dataBindings mutable Java Map passed directly by reference to the guest context
     * @param timeoutMs    execution timeout in milliseconds
     * @return Mono emitting ExecutionResponseDto upon completion
     */
    default Mono<ExecutionResponseDto> executeWithData(String language, String code,
                                                        Map<String, Object> dataBindings, long timeoutMs) {
        ExecutionRequestDto dto = new ExecutionRequestDto(language, code, timeoutMs, dataBindings);
        return execute(dto);
    }
}
