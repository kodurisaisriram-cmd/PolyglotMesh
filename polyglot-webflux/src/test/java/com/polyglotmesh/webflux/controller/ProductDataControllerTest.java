package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.config.DataSeeder;
import com.polyglotmesh.webflux.dto.DataExecutionRequest;
import com.polyglotmesh.webflux.dto.DataExecutionResponse;
import com.polyglotmesh.webflux.repository.ProductRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "30000")
class ProductDataControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private DataSeeder dataSeeder;

    @Test
    @DisplayName("GET /api/data/products returns HTTP 200 with five demonstration products from MongoDB")
    void testGetProductsCanonicalPath() {
        webTestClient.get()
                .uri("/api/data/products")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$").isArray()
                .jsonPath("$.length()").isEqualTo(5)
                .jsonPath("$[0].id").isEqualTo("prod-101")
                .jsonPath("$[0].product").isEqualTo("Cloud Compute Plan")
                .jsonPath("$[0].price").isNumber()
                .jsonPath("$[0].demand").isNumber()
                .jsonPath("$[0].sales").isNumber()
                .jsonPath("$[1].product").isEqualTo("Enterprise License")
                .jsonPath("$[2].product").isEqualTo("Analytics Add-on")
                .jsonPath("$[3].product").isEqualTo("Managed Vector Store")
                .jsonPath("$[4].product").isEqualTo("Edge API Gateway");
    }

    @Test
    @DisplayName("GET /api/v1/data/products returns HTTP 200 with five demonstration products")
    void testGetProductsVersionedPath() {
        webTestClient.get()
                .uri("/api/v1/data/products")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(5)
                .jsonPath("$[0].product").isEqualTo("Cloud Compute Plan");
    }

    @Test
    @DisplayName("MongoDB DataSeeder seeds empty collection and skips duplicates on repeated startup")
    void testMongoDbSeedAndDuplicatePrevention() {
        StepVerifier.create(productRepository.deleteAll().then(dataSeeder.seedIfEmpty()))
                .expectNext(5L)
                .verifyComplete();

        StepVerifier.create(dataSeeder.seedIfEmpty())
                .expectNext(0L)
                .verifyComplete();

        StepVerifier.create(productRepository.count())
                .expectNext(5L)
                .verifyComplete();
    }

    @Test
    @DisplayName("POST /api/data/execute binds MongoDB product directly into Python Java Map and returns mutatedData")
    void testZeroSerializationPythonDataBindingExecution() {
        String pythonCode = """
                name = contextData['product']
                base_price = contextData['basePrice']
                demand = contextData['demandFactor']
                sales = contextData['sales']
                adjusted_price = round(base_price * (1 + (demand - 1) * 0.10), 2)
                projected_revenue = round(adjusted_price * sales, 2)
                contextData['adjustedPrice'] = adjusted_price
                contextData['projectedRevenue'] = projected_revenue
                contextData['bindingMode'] = 'ZERO_SERIALIZATION_JAVA_MAP'
                print(f"{name}: {base_price} -> {adjusted_price} (rev={projected_revenue})")
                """;

        DataExecutionRequest request = new DataExecutionRequest("prod-101", "python", pythonCode, 25000L);

        DataExecutionResponse response = webTestClient.post()
                .uri("/api/data/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody(DataExecutionResponse.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(response);
        assertNotNull(response.getExecution());
        assertTrue(response.getExecution().isSuccess());
        assertEquals("python", response.getExecution().getLanguage());
        assertNull(response.getExecution().getError());
        assertTrue(response.getExecution().getOutput().contains("Cloud Compute Plan"));

        assertNotNull(response.getMutatedData());
        assertEquals("prod-101", response.getMutatedData().get("id"));
        assertEquals("Cloud Compute Plan", response.getMutatedData().get("product"));
        assertEquals(1200.0, ((Number) response.getMutatedData().get("basePrice")).doubleValue());
        assertEquals(1.45, ((Number) response.getMutatedData().get("demandFactor")).doubleValue());
        assertEquals(320, ((Number) response.getMutatedData().get("sales")).intValue());
        assertEquals(1254.0, ((Number) response.getMutatedData().get("adjustedPrice")).doubleValue(), 0.01);
        assertEquals(401280.0, ((Number) response.getMutatedData().get("projectedRevenue")).doubleValue(), 0.01);
        assertEquals("ZERO_SERIALIZATION_JAVA_MAP", response.getMutatedData().get("bindingMode"));
    }

    @Test
    @DisplayName("POST /api/v1/data/execute binds MongoDB product into JavaScript Java Map and mutates in memory")
    void testZeroSerializationJavaScriptDataBindingExecution() {
        String jsCode = """
                const base = contextData.get('basePrice');
                const demand = contextData.get('demandFactor');
                const finalPrice = base * demand;
                contextData.put('jsCalculatedPrice', finalPrice);
                console.log(contextData.get('product') + ': ' + finalPrice);
                """;

        DataExecutionRequest request = new DataExecutionRequest("prod-102", "js", jsCode, 10000L);

        DataExecutionResponse response = webTestClient.post()
                .uri("/api/v1/data/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody(DataExecutionResponse.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(response);
        assertTrue(response.getExecution().isSuccess());
        assertEquals("javascript", response.getExecution().getLanguage());
        assertTrue(response.getExecution().getOutput().contains("Enterprise License"));
        assertEquals(1105.0, ((Number) response.getMutatedData().get("jsCalculatedPrice")).doubleValue(), 0.01);
    }

    @Test
    @DisplayName("POST /api/data/execute returns HTTP 404 for unknown product and HTTP 400 for invalid input")
    void testDataExecuteNotFoundAndValidation() {
        webTestClient.post()
                .uri("/api/data/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new DataExecutionRequest("missing-product-999", "python", "print(1)", 5000L))
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.errorCode").isEqualTo("RESOURCE_NOT_FOUND");

        webTestClient.post()
                .uri("/api/data/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new DataExecutionRequest("", "ruby", "", 5000L))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errorCode").isEqualTo("VALIDATION_FAILED");
    }

    @Test
    @DisplayName("POST /api/data/execute preserves sandbox restrictions and blocks host file access")
    void testDataExecutePreservesSandboxRestrictions() {
        String hostilePython = """
                with open('C:/Windows/System32/drivers/etc/hosts', 'r') as f:
                    print(f.read())
                """;

        DataExecutionResponse response = webTestClient.post()
                .uri("/api/data/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new DataExecutionRequest("prod-101", "python", hostilePython, 10000L))
                .exchange()
                .expectStatus().isOk()
                .expectBody(DataExecutionResponse.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(response);
        assertFalse(response.getExecution().isSuccess());
        assertNotNull(response.getExecution().getError());
        assertTrue(response.getExecution().getError().contains("Security restriction")
                || response.getExecution().getError().contains("not permitted")
                || response.getExecution().getError().contains("denied"));
    }
}
