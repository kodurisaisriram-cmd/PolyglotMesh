package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.dto.ScriptRequestDto;
import com.polyglotmesh.webflux.model.ScriptDocument;
import com.polyglotmesh.webflux.repository.ScriptRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "30000")
class ScriptControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private ScriptRepository scriptRepository;

    private final List<String> createdScriptIds = new ArrayList<>();

    @AfterEach
    void cleanupTestScripts() {
        for (String id : createdScriptIds) {
            scriptRepository.deleteById(id).block();
        }
        createdScriptIds.clear();
    }

    @Test
    @DisplayName("Full MongoDB CRUD lifecycle works on /api/scripts and preserves createdAt on update")
    void testScriptCrudLifecycleCanonicalPath() throws InterruptedException {
        ScriptRequestDto createRequest = new ScriptRequestDto(
                "Pricing Script Test",
                "py",
                "print('Initial Price: 100')"
        );

        ScriptDocument created = webTestClient.post()
                .uri("/api/scripts")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createRequest)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(ScriptDocument.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(created);
        assertNotNull(created.getId());
        createdScriptIds.add(created.getId());
        assertEquals("Pricing Script Test", created.getName());
        assertEquals("python", created.getLanguage());
        assertNotNull(created.getCreatedAt());
        assertNotNull(created.getUpdatedAt());

        // Retrieve by ID
        webTestClient.get()
                .uri("/api/scripts/" + created.getId())
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(created.getId())
                .jsonPath("$.name").isEqualTo("Pricing Script Test")
                .jsonPath("$.language").isEqualTo("python");

        // Ensure updatedAt timestamp strictly advances across Instant resolution
        Thread.sleep(15);

        ScriptRequestDto updateRequest = new ScriptRequestDto(
                "Pricing Script v2",
                "js",
                "console.log('Updated JS');"
        );

        ScriptDocument updated = webTestClient.put()
                .uri("/api/v1/scripts/" + created.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(updateRequest)
                .exchange()
                .expectStatus().isOk()
                .expectBody(ScriptDocument.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(updated);
        assertEquals(created.getId(), updated.getId());
        assertEquals("Pricing Script v2", updated.getName());
        assertEquals("javascript", updated.getLanguage());
        assertEquals("console.log('Updated JS');", updated.getCode());
        assertEquals(created.getCreatedAt(), updated.getCreatedAt());
        assertTrue(updated.getUpdatedAt().isAfter(created.getUpdatedAt()));

        // List all scripts and confirm updated entry appears
        List<ScriptDocument> listed = webTestClient.get()
                .uri("/api/scripts")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(ScriptDocument.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(listed);
        assertTrue(listed.stream().anyMatch(s -> created.getId().equals(s.getId())));

        // Delete script and confirm subsequent GET returns 404
        webTestClient.delete()
                .uri("/api/scripts/" + created.getId())
                .exchange()
                .expectStatus().isNoContent();

        webTestClient.get()
                .uri("/api/scripts/" + created.getId())
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.errorCode").isEqualTo("RESOURCE_NOT_FOUND");
    }

    @Test
    @DisplayName("GET, PUT, DELETE return HTTP 404 for nonexistent script ID and POST/PUT validate payload")
    void testNotFoundAndValidationErrors() {
        webTestClient.get()
                .uri("/api/scripts/nonexistent-script-999")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("RESOURCE_NOT_FOUND");

        webTestClient.put()
                .uri("/api/scripts/nonexistent-script-999")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ScriptRequestDto("Valid Name", "python", "print(1)"))
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("RESOURCE_NOT_FOUND");

        webTestClient.delete()
                .uri("/api/scripts/nonexistent-script-999")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("RESOURCE_NOT_FOUND");

        // Blank name & unsupported language -> 400 VALIDATION_FAILED
        webTestClient.post()
                .uri("/api/v1/scripts")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ScriptRequestDto("", "ruby", ""))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.errorCode").isEqualTo("VALIDATION_FAILED");
    }
}
