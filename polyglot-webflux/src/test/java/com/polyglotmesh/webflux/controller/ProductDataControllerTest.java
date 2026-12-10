package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.config.DataSeeder;
import com.polyglotmesh.webflux.repository.ProductRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.test.StepVerifier;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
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
}
