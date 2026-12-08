package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.dto.BenchmarkRequestDto;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.exception.GlobalExceptionHandler;
import com.polyglotmesh.webflux.service.BenchmarkService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class BenchmarkControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    @DisplayName("GET /api/v1/benchmark/status reports PENDING_MERGE while PolyglotBenchmarkService is absent from develop")
    void testGetBenchmarkStatusVersionedPath() {
        webTestClient.get()
                .uri("/api/v1/benchmark/status")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.benchmarkEngineAvailable").isEqualTo(false)
                .jsonPath("$.requiredEngineClass").isEqualTo("com.polyglotmesh.service.PolyglotBenchmarkService")
                .jsonPath("$.integrationState").isEqualTo("PENDING_MERGE")
                .jsonPath("$.sourceBranch").isEqualTo("feature/backend-graalvm");
    }

    @Test
    @DisplayName("GET /api/benchmark/status canonical path reports PENDING_MERGE status")
    void testGetBenchmarkStatusCanonicalPath() {
        webTestClient.get()
                .uri("/api/benchmark/status")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.integrationState").isEqualTo("PENDING_MERGE");
    }

    @Test
    @DisplayName("POST /api/v1/benchmark returns HTTP 503 ENGINE_UNAVAILABLE while PolyglotBenchmarkService is unmerged")
    void testPostBenchmarkReturns503WhenPendingMerge() {
        BenchmarkRequestDto request = new BenchmarkRequestDto("python", "print('Benchmark Test')");

        webTestClient.post()
                .uri("/api/v1/benchmark")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.errorCode").isEqualTo("ENGINE_UNAVAILABLE");
    }

    @Test
    @DisplayName("POST /api/benchmark canonical path validates unsupported language with HTTP 400")
    void testPostBenchmarkUnsupportedLanguageReturns400() {
        BenchmarkRequestDto request = new BenchmarkRequestDto("ruby", "puts 'hi'");

        webTestClient.post()
                .uri("/api/benchmark")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.errorCode").isEqualTo("VALIDATION_FAILED");
    }

    @Test
    @DisplayName("POST /api/v1/benchmark rejects blank code with HTTP 400")
    void testPostBenchmarkBlankCodeReturns400() {
        BenchmarkRequestDto request = new BenchmarkRequestDto("python", "   ");

        webTestClient.post()
                .uri("/api/v1/benchmark")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("VALIDATION_FAILED");
    }

    @Test
    @DisplayName("POST /api/benchmark serializes BenchmarkResponseDto fields when benchmark service succeeds")
    void testPostBenchmarkReturnsEngineFieldsWhenAvailable() {
        BenchmarkService availableStub = new BenchmarkService() {
            @Override
            public Mono<BenchmarkResponseDto> runBenchmark(BenchmarkRequestDto requestDto) {
                return Mono.just(new BenchmarkResponseDto(
                        "python",
                        true,
                        5L,
                        25L,
                        5.0,
                        20L,
                        "Hello Benchmark",
                        null
                ));
            }

            @Override
            public boolean isBenchmarkEngineAvailable() {
                return true;
            }
        };

        WebTestClient isolatedClient = WebTestClient
                .bindToController(new BenchmarkController(availableStub))
                .controllerAdvice(new GlobalExceptionHandler())
                .build();

        isolatedClient.post()
                .uri("/api/benchmark")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new BenchmarkRequestDto("python", "print('Hello Benchmark')"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.language").isEqualTo("python")
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.polyglotTimeMs").isEqualTo(5)
                .jsonPath("$.mockRestTimeMs").isEqualTo(25)
                .jsonPath("$.speedupRatio").isEqualTo(5.0)
                .jsonPath("$.latencySavedMs").isEqualTo(20)
                .jsonPath("$.output").isEqualTo("Hello Benchmark");
    }
}
