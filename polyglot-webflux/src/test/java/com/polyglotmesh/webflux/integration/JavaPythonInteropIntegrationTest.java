package com.polyglotmesh.webflux.integration;

import com.polyglotmesh.webflux.dto.ExecutionRequestDto;
import com.polyglotmesh.webflux.service.ReactiveExecutionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.test.StepVerifier;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests verifying Week 2 Mid-Assessment Java-Python HashMap interoperability:
 * passing a Java HashMap into Python, mutating it inside Python, and reading the updated
 * Java HashMap directly in JVM memory without an intermediate serialization step.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "30000")
class JavaPythonInteropIntegrationTest {

    @Autowired
    private ReactiveExecutionService reactiveExecutionService;

    @Autowired
    private WebTestClient webTestClient;

    @Test
    @DisplayName("Verify zero-serialization Java HashMap mutation by Python via ReactiveExecutionService")
    void testDirectHashMapInteropWithoutSerialization() {
        Map<String, Object> pricingContext = new HashMap<>();
        pricingContext.put("productId", "PROD-ENTERPRISE-101");
        pricingContext.put("basePrice", 1200.0);
        pricingContext.put("demandFactor", 1.25);
        pricingContext.put("customerTier", "VIP");

        String pythonScript = """
                base = contextData['basePrice']
                demand = contextData['demandFactor']
                tier = contextData['customerTier']
                final_price = base * demand
                if tier == 'VIP':
                    final_price = final_price * 0.90
                contextData['finalPrice'] = final_price
                contextData['discountApplied'] = '10% VIP Discount'
                contextData['engineStatus'] = 'SUCCESS_ZERO_SERIALIZATION'
                print(f'Python calculated final price: {final_price}')
                """;

        StepVerifier.create(reactiveExecutionService.executeWithData("python", pythonScript, pricingContext, 25000L))
                .assertNext(response -> {
                    assertTrue(response.isSuccess(), "Expected execution success, error: " + response.getError());
                    assertEquals("python", response.getLanguage());
                    assertNull(response.getError());
                    assertTrue(response.getOutput().contains("1350.0"));

                    // Exact same JVM HashMap instance returned with zero intermediate serialization
                    assertSame(pricingContext, response.getContextData());
                    assertEquals(1350.0, ((Number) pricingContext.get("finalPrice")).doubleValue(), 0.001);
                    assertEquals("10% VIP Discount", pricingContext.get("discountApplied"));
                    assertEquals("SUCCESS_ZERO_SERIALIZATION", pricingContext.get("engineStatus"));
                    assertEquals("PROD-ENTERPRISE-101", pricingContext.get("productId"));
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Verify POST /api/v1/execute supports optional contextData for Java-Python interoperability")
    void testExecuteEndpointWithContextData() {
        Map<String, Object> inputData = new HashMap<>();
        inputData.put("basePrice", 1000.0);
        inputData.put("demandFactor", 1.5);
        inputData.put("customerTier", "VIP");

        String pythonScript = """
                final_price = contextData['basePrice'] * contextData['demandFactor']
                if contextData['customerTier'] == 'VIP':
                    final_price = final_price * 0.90
                contextData['finalPrice'] = final_price
                contextData['processedBy'] = 'GraalPy'
                print('Updated price:', final_price)
                """;

        ExecutionRequestDto request = new ExecutionRequestDto("python", pythonScript, 25000L, inputData);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.language").isEqualTo("python")
                .jsonPath("$.output").value(org.hamcrest.Matchers.containsString("1350.0"))
                .jsonPath("$.contextData.finalPrice").isEqualTo(1350.0)
                .jsonPath("$.contextData.processedBy").isEqualTo("GraalPy");
    }

    @Test
    @DisplayName("Verify POST /api/v1/execute omits contextData when not supplied")
    void testExecuteEndpointOmitsNullContextData() {
        ExecutionRequestDto request = new ExecutionRequestDto("python", "print('No Context Data')", 25000L);

        webTestClient.post()
                .uri("/api/v1/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.output").isEqualTo("No Context Data")
                .jsonPath("$.contextData").doesNotExist();
    }
}
