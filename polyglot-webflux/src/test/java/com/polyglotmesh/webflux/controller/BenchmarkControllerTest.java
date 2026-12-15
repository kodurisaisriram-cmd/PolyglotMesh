package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.dto.BenchmarkRequestDto;
import com.polyglotmesh.webflux.dto.BenchmarkResponseDto;
import com.polyglotmesh.webflux.dto.ConcurrentBenchmarkResponseDto;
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

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "45000")
class BenchmarkControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    @DisplayName("GET /api/v1/benchmark/status reports INTEGRATED engine, concurrency bounds, and virtualThreadsEnabled")
    void testGetBenchmarkStatusVersionedPath() {
        webTestClient.get()
                .uri("/api/v1/benchmark/status")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.benchmarkEngineAvailable").isEqualTo(true)
                .jsonPath("$.requiredEngineClass").isEqualTo("com.polyglotmesh.service.PolyglotBenchmarkService")
                .jsonPath("$.integrationState").isEqualTo("INTEGRATED")
                .jsonPath("$.concurrentBenchmarkEngineAvailable").isEqualTo(true)
                .jsonPath("$.concurrentExecutionMode").isEqualTo("ENGINE_CONCURRENT_BENCHMARK_SERVICE")
                .jsonPath("$.defaultConcurrencyTasks").isEqualTo(10)
                .jsonPath("$.minConcurrencyTasks").isEqualTo(1)
                .jsonPath("$.maxConcurrencyTasks").isEqualTo(50)
                .jsonPath("$.virtualThreadsEnabled").isEqualTo(true)
                .jsonPath("$.sourceBranch").isEqualTo("develop");
    }

    @Test
    @DisplayName("GET /api/benchmark/status canonical path reports INTEGRATED status")
    void testGetBenchmarkStatusCanonicalPath() {
        webTestClient.get()
                .uri("/api/benchmark/status")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.integrationState").isEqualTo("INTEGRATED")
                .jsonPath("$.virtualThreadsEnabled").isEqualTo(true);
    }

    @Test
    @DisplayName("POST /api/v1/benchmark executes live PolyglotBenchmarkService and returns speedup metrics")
    void testPostBenchmarkLiveEngineExecution() {
        BenchmarkRequestDto request = new BenchmarkRequestDto("python", "print(10 + 20)");

        BenchmarkResponseDto response = webTestClient.post()
                .uri("/api/v1/benchmark")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody(BenchmarkResponseDto.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(response);
        assertTrue(response.isSuccess());
        assertEquals("python", response.getLanguage());
        assertTrue(response.getPolyglotTimeMs() >= 1);
        assertTrue(response.getMockRestTimeMs() > response.getPolyglotTimeMs());
        assertTrue(response.getSpeedupRatio() >= 1.0);
        assertTrue(response.getLatencySavedMs() > 0);
        assertEquals("30", response.getOutput());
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

            @Override
            public Mono<ConcurrentBenchmarkResponseDto> runConcurrencyBenchmark(int tasks) {
                return Mono.just(new ConcurrentBenchmarkResponseDto(
                        tasks, tasks, 0, 50L, 12.0, 200.0, "STUB"));
            }

            @Override
            public boolean isConcurrentBenchmarkEngineAvailable() {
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

    @Test
    @DisplayName("POST /api/benchmark/concurrency?tasks=10 executes 10 parallel GraalVM requests and returns throughput")
    void testConcurrencyBenchmarkWithTenTasks() {
        ConcurrentBenchmarkResponseDto result = webTestClient.post()
                .uri("/api/benchmark/concurrency?tasks=10")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody(ConcurrentBenchmarkResponseDto.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(result);
        assertEquals(10, result.getTotalRequests());
        assertEquals(10, result.getSuccessfulRequests());
        assertEquals(0, result.getFailedRequests());
        assertTrue(result.getTotalWallClockTimeMs() >= 1);
        assertTrue(result.getAverageLatencyMs() >= 0.0);
        assertTrue(result.getRequestsPerSecond() > 0.0);
        assertEquals("ENGINE_CONCURRENT_BENCHMARK_SERVICE", result.getExecutionSource());
    }

    @Test
    @DisplayName("POST /api/v1/benchmark/concurrency defaults to 10 tasks when query parameter is omitted")
    void testConcurrencyBenchmarkDefaultTasks() {
        webTestClient.post()
                .uri("/api/v1/benchmark/concurrency")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalRequests").isEqualTo(10)
                .jsonPath("$.successfulRequests").isEqualTo(10)
                .jsonPath("$.failedRequests").isEqualTo(0)
                .jsonPath("$.requestsPerSecond").isNumber();
    }

    @Test
    @DisplayName("POST /api/benchmark/concurrency rejects out-of-bounds and non-numeric tasks with HTTP 400")
    void testConcurrencyBenchmarkValidatesTaskBounds() {
        webTestClient.post()
                .uri("/api/benchmark/concurrency?tasks=0")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("ILLEGAL_ARGUMENT");

        webTestClient.post()
                .uri("/api/benchmark/concurrency?tasks=-3")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("ILLEGAL_ARGUMENT");

        webTestClient.post()
                .uri("/api/benchmark/concurrency?tasks=51")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("ILLEGAL_ARGUMENT");

        webTestClient.post()
                .uri("/api/benchmark/concurrency?tasks=abc")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("MALFORMED_REQUEST");
    }

    @Test
    @DisplayName("Health and startup metrics endpoints remain responsive while 10-task concurrency workload runs")
    void testBackendResponsivenessDuringConcurrentWorkload() {
        CompletableFuture<ConcurrentBenchmarkResponseDto> workloadFuture = CompletableFuture.supplyAsync(() ->
                webTestClient.post()
                        .uri("/api/v1/benchmark/concurrency?tasks=10")
                        .accept(MediaType.APPLICATION_JSON)
                        .exchange()
                        .expectStatus().isOk()
                        .expectBody(ConcurrentBenchmarkResponseDto.class)
                        .returnResult()
                        .getResponseBody());

        for (int i = 0; i < 3; i++) {
            webTestClient.get()
                    .uri("/api/v1/health")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.status").isEqualTo("UP");

            webTestClient.get()
                    .uri("/api/v1/metrics/startup")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.ready").isEqualTo(true);
        }

        ConcurrentBenchmarkResponseDto workloadResult = workloadFuture.join();
        assertNotNull(workloadResult);
        assertEquals(10, workloadResult.getSuccessfulRequests());
    }
}
