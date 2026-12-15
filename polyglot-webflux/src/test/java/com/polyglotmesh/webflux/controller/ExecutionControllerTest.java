package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.dto.ExecutionRequestDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "30000")
class ExecutionControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    @DisplayName("GET /api/v1/execute/status returns HTTP 200 with engine integration state INTEGRATED")
    void testEngineStatusEndpoint() {
        webTestClient.get()
                .uri("/api/v1/execute/status")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.engineAvailable").isEqualTo(true)
                .jsonPath("$.integrationState").isEqualTo("INTEGRATED")
                .jsonPath("$.engineModule").isEqualTo("com.polyglotmesh:polyglot-engine")
                .jsonPath("$.supportedLanguages[0]").isEqualTo("python")
                .jsonPath("$.supportedLanguages[1]").isEqualTo("js")
                .jsonPath("$.reactiveBridge").isEqualTo("Schedulers.boundedElastic");
    }

    @Test
    @DisplayName("POST /api/v1/execute with missing language returns HTTP 400 Bad Request")
    void testExecuteMissingLanguageReturns400() {
        ExecutionRequestDto invalidRequest = new ExecutionRequestDto(null, "print('Hello')", 5000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(invalidRequest)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.error").isEqualTo("Validation Failed")
                .jsonPath("$.details").isNotEmpty();
    }

    @Test
    @DisplayName("POST /api/v1/execute with unsupported language returns HTTP 400 Bad Request")
    void testExecuteUnsupportedLanguageReturns400() {
        ExecutionRequestDto unsupportedLanguageRequest = new ExecutionRequestDto("ruby", "puts 'Hello'", 5000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(unsupportedLanguageRequest)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.error").isEqualTo("Validation Failed");
    }

    @Test
    @DisplayName("POST /api/v1/execute with blank code returns HTTP 400 Bad Request")
    void testExecuteBlankCodeReturns400() {
        ExecutionRequestDto blankCodeRequest = new ExecutionRequestDto("python", "   ", 5000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(blankCodeRequest)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.error").isEqualTo("Validation Failed");
    }

    @Test
    @DisplayName("POST /api/v1/execute with timeout less than 100 ms returns HTTP 400 Bad Request")
    void testExecuteInvalidTimeoutReturns400() {
        ExecutionRequestDto invalidTimeoutRequest = new ExecutionRequestDto("python", "print('Hello')", 50L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(invalidTimeoutRequest)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400);
    }

    @Test
    @DisplayName("POST /api/v1/execute with timeout exceeding 30000 ms returns HTTP 400 Bad Request")
    void testExecuteTimeoutExceedingMaxReturns400() {
        ExecutionRequestDto excessiveTimeoutRequest = new ExecutionRequestDto("python", "print('Hello')", 35000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(excessiveTimeoutRequest)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.error").isEqualTo("Validation Failed");
    }

    @Test
    @DisplayName("POST /api/v1/execute with code exceeding 20000 characters returns HTTP 400 Bad Request")
    void testExecuteExcessiveCodeLengthReturns400() {
        String oversizedCode = "a".repeat(20001);
        ExecutionRequestDto oversizedRequest = new ExecutionRequestDto("python", oversizedCode, 5000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(oversizedRequest)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.error").isEqualTo("Validation Failed");
    }

    @Test
    @DisplayName("POST /api/v1/execute with malformed JSON body returns HTTP 400 Bad Request")
    void testExecuteMalformedJsonReturns400() {
        String malformedJson = "{ language: 'python', code: 'print(1)' "; // Missing closing brace

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(malformedJson)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.error").isEqualTo("Bad Request");
    }

    @Test
    @DisplayName("POST /api/v1/execute with valid Python script executes on GraalVM engine and returns 200 OK")
    void testExecutePythonScriptReturns200() {
        ExecutionRequestDto validPythonRequest = new ExecutionRequestDto("python", "print('Hello PolyglotMesh')", 25000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(validPythonRequest)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.language").isEqualTo("python")
                .jsonPath("$.output").isEqualTo("Hello PolyglotMesh")
                .jsonPath("$.error").isEmpty()
                .jsonPath("$.executionTimeMs").isNumber();
    }

    @Test
    @DisplayName("POST /api/v1/execute with valid JavaScript script executes on GraalVM engine and returns 200 OK")
    void testExecuteJavaScriptScriptReturns200() {
        ExecutionRequestDto validJsRequest = new ExecutionRequestDto("javascript", "console.log('Hello PolyglotMesh');", 15000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(validJsRequest)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.language").isEqualTo("javascript")
                .jsonPath("$.output").isEqualTo("Hello PolyglotMesh")
                .jsonPath("$.error").isEmpty()
                .jsonPath("$.executionTimeMs").isNumber();
    }

    @Test
    @DisplayName("POST /api/v1/execute with valid alias 'py' normalizes and executes on GraalVM engine")
    void testExecuteWithPyAliasPassesValidation() {
        ExecutionRequestDto pyRequest = new ExecutionRequestDto("py", "print('Hello from py')", 25000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(pyRequest)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.language").isEqualTo("python")
                .jsonPath("$.output").isEqualTo("Hello from py");
    }

    @Test
    @DisplayName("POST /api/v1/execute with valid alias 'js' normalizes and executes on GraalVM engine")
    void testExecuteWithJsAliasPassesValidation() {
        ExecutionRequestDto jsRequest = new ExecutionRequestDto("js", "console.log('Hello from js');", 15000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(jsRequest)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.language").isEqualTo("javascript")
                .jsonPath("$.output").isEqualTo("Hello from js");
    }

    @Test
    @DisplayName("POST /api/v1/execute with Python syntax error returns structured error with line number")
    void testExecutePythonSyntaxErrorReturnsStructuredError() {
        ExecutionRequestDto request = new ExecutionRequestDto("python", "def broken_func(:", 5000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.language").isEqualTo("python")
                .jsonPath("$.output").isEqualTo("")
                .jsonPath("$.error").value(org.hamcrest.Matchers.containsString("SyntaxError: invalid syntax"))
                .jsonPath("$.executionTimeMs").isNumber();
    }

    @Test
    @DisplayName("POST /api/v1/execute with Python runtime error returns clean guest error")
    void testExecutePythonRuntimeErrorReturnsStructuredError() {
        ExecutionRequestDto request = new ExecutionRequestDto("python", "print(1 / 0)", 5000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.language").isEqualTo("python")
                .jsonPath("$.output").isEqualTo("")
                .jsonPath("$.error").value(org.hamcrest.Matchers.containsString("ZeroDivisionError: division by zero"))
                .jsonPath("$.executionTimeMs").isNumber();
    }

    @Test
    @DisplayName("POST /api/v1/execute with Python infinite loop terminates via timeout watchdog")
    void testExecutePythonInfiniteLoopTimeoutReturnsStructuredError() {
        ExecutionRequestDto request = new ExecutionRequestDto("python", "while True:\n    pass", 500L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.language").isEqualTo("python")
                .jsonPath("$.output").isEqualTo("")
                .jsonPath("$.error").isEqualTo("Execution timed out after 500 ms")
                .jsonPath("$.executionTimeMs").isNumber();
    }

    @Test
    @DisplayName("POST /api/v1/execute with JavaScript syntax error returns structured error")
    void testExecuteJavaScriptSyntaxErrorReturnsStructuredError() {
        ExecutionRequestDto request = new ExecutionRequestDto("javascript", "function invalid( {", 5000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.language").isEqualTo("javascript")
                .jsonPath("$.output").isEqualTo("")
                .jsonPath("$.error").value(org.hamcrest.Matchers.containsString("SyntaxError"))
                .jsonPath("$.executionTimeMs").isNumber();
    }

    @Test
    @DisplayName("POST /api/v1/execute with JavaScript runtime error returns clean TypeError")
    void testExecuteJavaScriptRuntimeErrorReturnsStructuredError() {
        ExecutionRequestDto request = new ExecutionRequestDto("javascript", "null.foo();", 5000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.language").isEqualTo("javascript")
                .jsonPath("$.output").isEqualTo("")
                .jsonPath("$.error").value(org.hamcrest.Matchers.containsString("TypeError"))
                .jsonPath("$.executionTimeMs").isNumber();
    }

    @Test
    @DisplayName("POST /api/v1/execute with JavaScript infinite loop terminates via timeout watchdog")
    void testExecuteJavaScriptInfiniteLoopTimeoutReturnsStructuredError() {
        ExecutionRequestDto request = new ExecutionRequestDto("javascript", "while(true) {}", 500L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.language").isEqualTo("javascript")
                .jsonPath("$.output").isEqualTo("")
                .jsonPath("$.error").isEqualTo("Execution timed out after 500 ms")
                .jsonPath("$.executionTimeMs").isNumber();
    }

    @Test
    @DisplayName("Verify backend remains healthy and responsive after multiple failed executions")
    void testBackendRemainsHealthyAfterFailures() {
        // 1. Submit syntax error
        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ExecutionRequestDto("python", "def fail(:", 5000L))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false);

        // 2. Submit infinite loop timeout
        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ExecutionRequestDto("python", "while True: pass", 500L))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false);

        // 3. Submit runtime error
        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ExecutionRequestDto("javascript", "undefinedVar.test();", 5000L))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false);

        // 4. Verify health endpoint remains UP
        webTestClient.get()
                .uri("/api/v1/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");

        // 5. Verify subsequent valid code execution runs successfully
        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ExecutionRequestDto("python", "print('Recovered and Operational')", 15000L))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.output").isEqualTo("Recovered and Operational");
    }

    @Test
    @DisplayName("POST /api/execute canonical path executes JS code and GET /api/execute/status returns INTEGRATED")
    void testCanonicalExecuteEndpointsWork() {
        webTestClient.get()
                .uri("/api/execute/status")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.integrationState").isEqualTo("INTEGRATED");

        webTestClient.post()
                .uri("/api/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ExecutionRequestDto("js", "console.log(21 + 21);", 5000L))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.language").isEqualTo("javascript")
                .jsonPath("$.output").isEqualTo("42");
    }
}
