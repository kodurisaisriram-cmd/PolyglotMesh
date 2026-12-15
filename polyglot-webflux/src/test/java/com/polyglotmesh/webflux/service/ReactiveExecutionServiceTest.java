package com.polyglotmesh.webflux.service;

import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.webflux.config.PolyglotEngineProperties;
import com.polyglotmesh.webflux.dto.ExecutionRequestDto;
import com.polyglotmesh.webflux.dto.ExecutionResponseDto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReactiveExecutionServiceTest {

    private PolyglotExecutionService engine;
    private LanguageService languageService;
    private PolyglotEngineProperties properties;
    private ReactiveExecutionService executionService;

    @BeforeEach
    void setUp() {
        engine = new PolyglotExecutionService();
        properties = new PolyglotEngineProperties();
        languageService = new LanguageService(properties);
        executionService = new ReactiveExecutionService(engine, languageService, properties);
    }

    @AfterEach
    void tearDown() {
        executionService.shutdown();
    }

    @Test
    @DisplayName("Verify engine availability reports true when engine is injected")
    void testIsEngineAvailable() {
        assertTrue(executionService.isEngineAvailable());
    }

    @Test
    @DisplayName("Execute Python script successfully via reactive pipeline")
    void testExecutePythonScript() {
        ExecutionRequestDto request = new ExecutionRequestDto("python", "print('Hello PolyglotMesh')", 5000L);

        Mono<ExecutionResponseDto> responseMono = executionService.execute(request);

        StepVerifier.create(responseMono)
                .assertNext(response -> {
                    assertTrue(response.isSuccess());
                    assertEquals("python", response.getLanguage());
                    assertEquals("Hello PolyglotMesh", response.getOutput());
                    assertNull(response.getError());
                    assertTrue(response.getExecutionTimeMs() >= 0);
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Execute JavaScript script successfully via reactive pipeline")
    void testExecuteJavaScriptScript() {
        ExecutionRequestDto request = new ExecutionRequestDto("javascript", "console.log('Hello PolyglotMesh');", 5000L);

        Mono<ExecutionResponseDto> responseMono = executionService.execute(request);

        StepVerifier.create(responseMono)
                .assertNext(response -> {
                    assertTrue(response.isSuccess());
                    assertEquals("javascript", response.getLanguage());
                    assertEquals("Hello PolyglotMesh", response.getOutput());
                    assertNull(response.getError());
                    assertTrue(response.getExecutionTimeMs() >= 0);
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Execute Python with alias 'py' normalizes canonical language and executes")
    void testExecuteWithPyAlias() {
        ExecutionRequestDto request = new ExecutionRequestDto("py", "print(10 + 20)", 5000L);

        Mono<ExecutionResponseDto> responseMono = executionService.execute(request);

        StepVerifier.create(responseMono)
                .assertNext(response -> {
                    assertTrue(response.isSuccess());
                    assertEquals("python", response.getLanguage());
                    assertEquals("30", response.getOutput());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Execute JavaScript with alias 'js' normalizes canonical language and executes")
    void testExecuteWithJsAlias() {
        ExecutionRequestDto request = new ExecutionRequestDto("js", "console.log(40 + 2);", 5000L);

        Mono<ExecutionResponseDto> responseMono = executionService.execute(request);

        StepVerifier.create(responseMono)
                .assertNext(response -> {
                    assertTrue(response.isSuccess());
                    assertEquals("javascript", response.getLanguage());
                    assertEquals("42", response.getOutput());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Execute Python syntax error returns structured error with line number")
    void testExecutePythonSyntaxError() {
        ExecutionRequestDto request = new ExecutionRequestDto("python", "def bad_syntax(:", 5000L);

        Mono<ExecutionResponseDto> responseMono = executionService.execute(request);

        StepVerifier.create(responseMono)
                .assertNext(response -> {
                    assertTrue(!response.isSuccess());
                    assertEquals("python", response.getLanguage());
                    assertEquals("", response.getOutput());
                    assertNotNull(response.getError());
                    assertTrue(response.getError().contains("SyntaxError: invalid syntax"),
                            "Expected syntax error message: " + response.getError());
                    assertTrue(response.getExecutionTimeMs() >= 0);
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Execute Python runtime error returns clean guest error without host stack trace")
    void testExecutePythonRuntimeError() {
        ExecutionRequestDto request = new ExecutionRequestDto("python", "print(1 / 0)", 5000L);

        Mono<ExecutionResponseDto> responseMono = executionService.execute(request);

        StepVerifier.create(responseMono)
                .assertNext(response -> {
                    assertTrue(!response.isSuccess());
                    assertEquals("python", response.getLanguage());
                    assertEquals("", response.getOutput());
                    assertNotNull(response.getError());
                    assertTrue(response.getError().contains("ZeroDivisionError: division by zero"),
                            "Expected ZeroDivisionError: " + response.getError());
                    // Verify no Java host exception leaked
                    assertTrue(!response.getError().contains("org.graalvm.polyglot"),
                            "Host stack trace leaked in error: " + response.getError());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Execute Python infinite loop is terminated by timeout watchdog")
    void testExecutePythonInfiniteLoopTimeout() {
        ExecutionRequestDto request = new ExecutionRequestDto("python", "while True:\n    pass", 500L);

        Mono<ExecutionResponseDto> responseMono = executionService.execute(request);

        StepVerifier.create(responseMono)
                .assertNext(response -> {
                    assertTrue(!response.isSuccess());
                    assertEquals("python", response.getLanguage());
                    assertEquals("", response.getOutput());
                    assertEquals("Execution timed out after 500 ms", response.getError());
                    assertTrue(response.getExecutionTimeMs() >= 450,
                            "Execution time should reflect timeout: " + response.getExecutionTimeMs());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Execute JavaScript syntax error returns structured syntax error")
    void testExecuteJavaScriptSyntaxError() {
        ExecutionRequestDto request = new ExecutionRequestDto("javascript", "function bad( {", 5000L);

        Mono<ExecutionResponseDto> responseMono = executionService.execute(request);

        StepVerifier.create(responseMono)
                .assertNext(response -> {
                    assertTrue(!response.isSuccess());
                    assertEquals("javascript", response.getLanguage());
                    assertEquals("", response.getOutput());
                    assertNotNull(response.getError());
                    assertTrue(response.getError().contains("SyntaxError"),
                            "Expected SyntaxError: " + response.getError());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Execute JavaScript runtime error returns clean TypeError without host stack trace")
    void testExecuteJavaScriptRuntimeError() {
        ExecutionRequestDto request = new ExecutionRequestDto("javascript", "null.doSomething();", 5000L);

        Mono<ExecutionResponseDto> responseMono = executionService.execute(request);

        StepVerifier.create(responseMono)
                .assertNext(response -> {
                    assertTrue(!response.isSuccess());
                    assertEquals("javascript", response.getLanguage());
                    assertEquals("", response.getOutput());
                    assertNotNull(response.getError());
                    assertTrue(response.getError().contains("TypeError"),
                            "Expected TypeError: " + response.getError());
                    assertTrue(!response.getError().contains("org.graalvm.polyglot"),
                            "Host stack trace leaked in error: " + response.getError());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Execute JavaScript infinite loop is terminated by timeout watchdog")
    void testExecuteJavaScriptInfiniteLoopTimeout() {
        ExecutionRequestDto request = new ExecutionRequestDto("javascript", "while(true) {}", 500L);

        Mono<ExecutionResponseDto> responseMono = executionService.execute(request);

        StepVerifier.create(responseMono)
                .assertNext(response -> {
                    assertTrue(!response.isSuccess());
                    assertEquals("javascript", response.getLanguage());
                    assertEquals("", response.getOutput());
                    assertEquals("Execution timed out after 500 ms", response.getError());
                    assertTrue(response.getExecutionTimeMs() >= 450,
                            "Execution time should reflect timeout: " + response.getExecutionTimeMs());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Verify formatErrorMessage translates timeouts and strips engine internals")
    void testFormatErrorMessageTranslations() {
        // Timeout translation
        assertEquals("Execution timed out after 5000 ms",
                executionService.formatErrorMessage("[TIMEOUT ERROR] Execution exceeded maximum time limit of 5000 ms. Forcefully aborted.", 5000L));

        // Syntax error formatting with line number
        assertEquals("SyntaxError: invalid syntax (line 1)",
                executionService.formatErrorMessage("[Syntax Error] SyntaxError: invalid syntax (<string>, line 1)", 5000L));

        // Runtime error formatting
        assertEquals("ZeroDivisionError: division by zero",
                executionService.formatErrorMessage("[Runtime Error] ZeroDivisionError: division by zero", 5000L));

        // Security sandbox blocked
        assertEquals("Access to host filesystem denied",
                executionService.formatErrorMessage("[SECURITY SANDBOX BLOCKED] Access to host filesystem denied", 5000L));

        // Null / blank fallback
        assertEquals("Unknown execution error", executionService.formatErrorMessage(null, 5000L));
        assertEquals("Unknown execution error", executionService.formatErrorMessage("   ", 5000L));
    }

    @Test
    @DisplayName("Verify reactive cancellation via StepVerifier does not crash pipeline")
    void testReactiveCancellation() {
        ExecutionRequestDto request = new ExecutionRequestDto("python", "while True:\n    pass", 2000L);

        Mono<ExecutionResponseDto> responseMono = executionService.execute(request);

        StepVerifier.create(responseMono)
                .thenCancel()
                .verify();
    }

    @Test
    @DisplayName("Verify ReactorThreadGuard blocks execution on non-blocking threads and offloads cleanly onto polyglot-worker")
    void testNonBlockingThreadIsolation() {
        StepVerifier.create(
                        Mono.fromCallable(() -> {
                                    assertTrue(Schedulers.isInNonBlockingThread());
                                    assertThrows(IllegalStateException.class,
                                            () -> ReactorThreadGuard.assertOffloadedFromNonBlockingThread("test-op"));
                                    return true;
                                })
                                .subscribeOn(Schedulers.parallel())
                )
                .expectNext(true)
                .verifyComplete();

        ExecutionRequestDto request = new ExecutionRequestDto("js", "console.log('isolated');", 5000L);
        StepVerifier.create(
                        executionService.execute(request)
                                .subscribeOn(Schedulers.parallel())
                )
                .assertNext(response -> {
                    assertTrue(response.isSuccess());
                    assertEquals("isolated", response.getOutput());
                })
                .verifyComplete();
    }
}
