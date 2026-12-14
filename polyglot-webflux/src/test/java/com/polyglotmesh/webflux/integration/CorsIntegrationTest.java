package com.polyglotmesh.webflux.integration;

import com.polyglotmesh.webflux.dto.ExecutionRequestDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.DefaultCorsProcessor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "30000")
class CorsIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private WebTestClient webTestClient;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    @Test
    @DisplayName("Unit test DefaultCorsProcessor with absolute URI")
    void testDirectProcessorWithAbsoluteUri() {
        MockServerHttpRequest req = MockServerHttpRequest
                .options("http://localhost:8080/api/v1/execute")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "Content-Type")
                .build();
        MockServerWebExchange ex = MockServerWebExchange.from(req);

        DefaultCorsProcessor processor = new DefaultCorsProcessor();
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOrigin("http://localhost:5173");
        config.addAllowedMethod("POST");
        config.addAllowedHeader("*");
        config.setMaxAge(3600L);

        boolean ok = processor.process(config, ex);
        System.out.println("ABSOLUTE PROCESS RESULT: " + ok + ", status: " + ex.getResponse().getStatusCode());
        assertTrue(ok);
        assertEquals("http://localhost:5173", ex.getResponse().getHeaders().getFirst("Access-Control-Allow-Origin"));
    }

    @Test
    @DisplayName("Preflight OPTIONS /api/v1/execute from Vite frontend (localhost:5173) returns 200 and CORS headers")
    void testPreflightCorsOptionsOnExecuteEndpointVite() {
        webTestClient.options()
                .uri(url("/api/v1/execute"))
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Content-Type")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173")
                .expectHeader().value(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, methods ->
                        assertTrue(methods.contains("POST")))
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_MAX_AGE, "3600");
    }

    @Test
    @DisplayName("Preflight OPTIONS /api/v1/execute from React frontend (localhost:3000) returns 200 and CORS headers")
    void testPreflightCorsOptionsOnExecuteEndpointReact() {
        webTestClient.options()
                .uri(url("/api/v1/execute"))
                .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Content-Type,Authorization")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000")
                .expectHeader().value(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, methods ->
                        assertTrue(methods.contains("POST")))
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_MAX_AGE, "3600");
    }

    @Test
    @DisplayName("Preflight OPTIONS /api/v1/languages from React frontend returns 200 and CORS headers")
    void testPreflightCorsOptionsOnLanguagesEndpoint() {
        webTestClient.options()
                .uri(url("/api/v1/languages"))
                .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000")
                .expectHeader().value(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, methods ->
                        assertTrue(methods.contains("GET")));
    }

    @Test
    @DisplayName("Actual GET /api/v1/languages with Vite Origin returns Access-Control-Allow-Origin")
    void testActualRequestWithViteOriginReturnsCorsHeaders() {
        webTestClient.get()
                .uri(url("/api/v1/languages"))
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173")
                .expectBody()
                .jsonPath("$.languages").isArray();
    }

    @Test
    @DisplayName("Actual POST /api/v1/execute with React Origin executes code and returns Access-Control-Allow-Origin")
    void testActualRequestWithReactOriginReturnsCorsHeaders() {
        ExecutionRequestDto request = new ExecutionRequestDto("javascript", "console.log('CORS Verified');", 5000L);

        webTestClient.post()
                .uri(url("/api/v1/execute"))
                .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000")
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.output").isEqualTo("CORS Verified");
    }

    @Test
    @DisplayName("Actual GET /api/v1/health with 127.0.0.1:5173 Origin returns Access-Control-Allow-Origin")
    void testActualRequestWithLoopbackOriginReturnsCorsHeaders() {
        webTestClient.get()
                .uri(url("/api/v1/health"))
                .header(HttpHeaders.ORIGIN, "http://127.0.0.1:5173")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://127.0.0.1:5173")
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }

    @Test
    @DisplayName("Preflight OPTIONS with disallowed origin returns 403 Forbidden or omits Allow-Origin header")
    void testDisallowedOriginPreflight() {
        webTestClient.options()
                .uri(url("/api/v1/execute"))
                .header(HttpHeaders.ORIGIN, "http://malicious-site.example.com")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .exchange()
                .expectHeader().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
    }
}
