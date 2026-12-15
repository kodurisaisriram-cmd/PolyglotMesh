package com.polyglotmesh.webflux.exception;

import com.polyglotmesh.webflux.dto.ErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebInputException;
import reactor.test.StepVerifier;

import java.util.concurrent.RejectedExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;
    private MockServerWebExchange exchange;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/v1/execute").build());
    }

    @Test
    @DisplayName("Handle UnsupportedLanguageException returns HTTP 400 Bad Request")
    void testHandleUnsupportedLanguageException() {
        UnsupportedLanguageException ex = new UnsupportedLanguageException("ruby");

        StepVerifier.create(exceptionHandler.handleUnsupportedLanguage(ex, exchange))
                .assertNext(response -> {
                    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
                    ErrorResponse body = response.getBody();
                    assertNotNull(body);
                    assertFalse(body.isSuccess());
                    assertEquals("UNSUPPORTED_LANGUAGE", body.getErrorCode());
                    assertEquals(400, body.getStatus());
                    assertTrue(body.getMessage().contains("ruby"));
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Handle EngineUnavailableException returns HTTP 503 Service Unavailable")
    void testHandleEngineUnavailableException() {
        EngineUnavailableException ex = new EngineUnavailableException("Engine offline");

        StepVerifier.create(exceptionHandler.handleEngineUnavailable(ex, exchange))
                .assertNext(response -> {
                    assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
                    ErrorResponse body = response.getBody();
                    assertNotNull(body);
                    assertFalse(body.isSuccess());
                    assertEquals("ENGINE_UNAVAILABLE", body.getErrorCode());
                    assertEquals(503, body.getStatus());
                    assertEquals("Engine offline", body.getMessage());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Handle ServerWebInputException returns HTTP 400 Bad Request")
    void testHandleServerWebInputException() {
        ServerWebInputException ex = new ServerWebInputException("Malformed payload");

        StepVerifier.create(exceptionHandler.handleServerWebInputException(ex, exchange))
                .assertNext(response -> {
                    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
                    ErrorResponse body = response.getBody();
                    assertNotNull(body);
                    assertFalse(body.isSuccess());
                    assertEquals("MALFORMED_REQUEST", body.getErrorCode());
                    assertEquals(400, body.getStatus());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Handle ResponseStatusException returns exact response status code (e.g. 404)")
    void testHandleResponseStatusException() {
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found");

        StepVerifier.create(exceptionHandler.handleResponseStatusException(ex, exchange))
                .assertNext(response -> {
                    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
                    ErrorResponse body = response.getBody();
                    assertNotNull(body);
                    assertFalse(body.isSuccess());
                    assertEquals(404, body.getStatus());
                    assertEquals("Resource not found", body.getMessage());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Handle IllegalArgumentException returns HTTP 400 Bad Request")
    void testHandleIllegalArgumentException() {
        IllegalArgumentException ex = new IllegalArgumentException("Invalid parameter value");

        StepVerifier.create(exceptionHandler.handleIllegalArgumentException(ex, exchange))
                .assertNext(response -> {
                    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
                    ErrorResponse body = response.getBody();
                    assertNotNull(body);
                    assertFalse(body.isSuccess());
                    assertEquals("ILLEGAL_ARGUMENT", body.getErrorCode());
                    assertEquals(400, body.getStatus());
                    assertEquals("Invalid parameter value", body.getMessage());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Handle RejectedExecutionException returns HTTP 429 Too Many Requests")
    void testHandleRejectedExecutionException() {
        RejectedExecutionException ex = new RejectedExecutionException("Pool full");

        StepVerifier.create(exceptionHandler.handleRejectedExecution(ex, exchange))
                .assertNext(response -> {
                    assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
                    ErrorResponse body = response.getBody();
                    assertNotNull(body);
                    assertFalse(body.isSuccess());
                    assertEquals("EXECUTION_CAPACITY_EXCEEDED", body.getErrorCode());
                    assertEquals(429, body.getStatus());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Handle generic Exception returns HTTP 500 without leaking stack trace")
    void testHandleGenericExceptionDoesNotLeakStackTrace() {
        RuntimeException ex = new RuntimeException("Sensitive internal database connection error");

        StepVerifier.create(exceptionHandler.handleGenericException(ex, exchange))
                .assertNext(response -> {
                    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
                    ErrorResponse body = response.getBody();
                    assertNotNull(body);
                    assertFalse(body.isSuccess());
                    assertEquals("INTERNAL_SERVER_ERROR", body.getErrorCode());
                    assertEquals(500, body.getStatus());
                    // Verify internal exception message is NOT exposed to client
                    assertFalse(body.getMessage().contains("Sensitive internal database"));
                    assertEquals("An unexpected server error occurred. Please contact the administrator.", body.getMessage());
                    assertTrue(body.getDetails().isEmpty());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Handle ResourceNotFoundException returns HTTP 404 Not Found with RESOURCE_NOT_FOUND code")
    void testHandleResourceNotFoundException() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Script not found with id: s-404");

        StepVerifier.create(exceptionHandler.handleResourceNotFound(ex, exchange))
                .assertNext(response -> {
                    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
                    ErrorResponse body = response.getBody();
                    assertNotNull(body);
                    assertFalse(body.isSuccess());
                    assertEquals("RESOURCE_NOT_FOUND", body.getErrorCode());
                    assertEquals(404, body.getStatus());
                    assertTrue(body.getMessage().contains("s-404"));
                })
                .verifyComplete();
    }
}
