package com.polyglotmesh.webflux.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class MetricsControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    @DisplayName("GET /api/v1/metrics/startup returns HTTP 200 with runtime info, startupDurationMs, and uptimeMs")
    void testGetStartupMetricsVersionedPath() {
        webTestClient.get()
                .uri("/api/v1/metrics/startup")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.application").isEqualTo("PolyglotMesh")
                .jsonPath("$.module").isEqualTo("polyglot-webflux")
                .jsonPath("$.runtimeMode").isEqualTo("JVM")
                .jsonPath("$.runtimeId").isNotEmpty()
                .jsonPath("$.javaVersion").isNotEmpty()
                .jsonPath("$.ready").isEqualTo(true)
                .jsonPath("$.startupDurationMs").isNumber()
                .jsonPath("$.processToReadyMs").isNumber()
                .jsonPath("$.uptimeMs").isNumber()
                .jsonPath("$.uptimeSupported").isEqualTo(true)
                .jsonPath("$.readyTimestamp").isNotEmpty()
                .jsonPath("$.timestamp").isNotEmpty()
                .jsonPath("$.engineStartupIntegration").isEqualTo("PENDING_MERGE");
    }

    @Test
    @DisplayName("GET /api/metrics/startup canonical path returns HTTP 200 with startup metrics")
    void testGetStartupMetricsCanonicalPath() {
        webTestClient.get()
                .uri("/api/metrics/startup")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.application").isEqualTo("PolyglotMesh")
                .jsonPath("$.ready").isEqualTo(true)
                .jsonPath("$.uptimeMs").isNumber();
    }
}
