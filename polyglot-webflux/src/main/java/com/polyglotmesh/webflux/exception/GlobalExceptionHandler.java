package com.polyglotmesh.webflux.exception;

import com.polyglotmesh.webflux.dto.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import java.util.stream.Collectors;

/**
 * Centralized reactive exception handler for REST controllers.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleValidationException(
            WebExchangeBindException ex, ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        List<String> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> String.format("%s: %s", err.getField(), err.getDefaultMessage()))
                .collect(Collectors.toList());

        log.warn("Validation error on path {}: {}", path, errors);

        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "VALIDATION_FAILED",
                "Validation Failed",
                "Request body contains invalid fields",
                path,
                errors
        );
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse));
    }

    @ExceptionHandler(ServerWebInputException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleServerWebInputException(
            ServerWebInputException ex, ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        log.warn("Malformed input received on path {}: {}", path, ex.getReason());

        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "MALFORMED_REQUEST",
                "Bad Request",
                "Malformed request body or invalid parameters: " + ex.getReason(),
                path,
                List.of(ex.getMessage() != null ? ex.getMessage() : "Malformed input payload")
        );
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse));
    }

    @ExceptionHandler(UnsupportedLanguageException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleUnsupportedLanguage(
            UnsupportedLanguageException ex, ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        log.warn("Unsupported language on path {}: {}", path, ex.getMessage());

        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "UNSUPPORTED_LANGUAGE",
                "Unsupported Language",
                ex.getMessage(),
                path,
                List.of(ex.getMessage())
        );
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse));
    }

    @ExceptionHandler(EngineUnavailableException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleEngineUnavailable(
            EngineUnavailableException ex, ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        log.error("Execution engine unavailable on path {}: {}", path, ex.getMessage());

        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.SERVICE_UNAVAILABLE.value(),
                "ENGINE_UNAVAILABLE",
                "Engine Service Unavailable",
                ex.getMessage(),
                path,
                List.of(ex.getMessage())
        );
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(errorResponse));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleResourceNotFound(
            ResourceNotFoundException ex, ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        log.warn("Resource not found on path {}: {}", path, ex.getMessage());

        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                "RESOURCE_NOT_FOUND",
                "Not Found",
                ex.getMessage(),
                path,
                List.of(ex.getMessage())
        );
        return Mono.just(ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleResponseStatusException(
            ResponseStatusException ex, ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        log.warn("Response status exception on path {}: {}", path, ex.getMessage());

        String errorName = ex.getStatusCode().toString();
        String message = ex.getReason() != null ? ex.getReason() : errorName;

        ErrorResponse errorResponse = new ErrorResponse(
                ex.getStatusCode().value(),
                errorName,
                errorName,
                message,
                path,
                List.of(message)
        );
        return Mono.just(ResponseEntity.status(ex.getStatusCode()).body(errorResponse));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleIllegalArgumentException(
            IllegalArgumentException ex, ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        log.warn("Illegal argument on path {}: {}", path, ex.getMessage());

        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                "ILLEGAL_ARGUMENT",
                "Bad Request",
                ex.getMessage(),
                path,
                List.of(ex.getMessage())
        );
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse));
    }

    @ExceptionHandler(RejectedExecutionException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleRejectedExecution(
            RejectedExecutionException ex, ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        log.error("Execution worker capacity saturated on path {}: {}", path, ex.getMessage());

        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.TOO_MANY_REQUESTS.value(),
                "EXECUTION_CAPACITY_EXCEEDED",
                "Too Many Requests",
                "Execution engine worker pool is currently saturated. Please retry shortly.",
                path,
                List.of("Maximum concurrent worker threads and task queue capacity reached")
        );
        return Mono.just(ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(errorResponse));
    }

    @ExceptionHandler(Exception.class)
    public Mono<ResponseEntity<ErrorResponse>> handleGenericException(
            Exception ex, ServerWebExchange exchange) {
        String path = exchange.getRequest().getPath().value();
        log.error("Unhandled internal error on path {}: {}", path, ex.getMessage(), ex);

        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "INTERNAL_SERVER_ERROR",
                "Internal Server Error",
                "An unexpected server error occurred. Please contact the administrator.",
                path,
                List.of()
        );
        return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse));
    }
}
