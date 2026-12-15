package com.polyglotmesh.webflux.config;

import com.polyglotmesh.webflux.model.ProductDocument;
import com.polyglotmesh.webflux.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

/**
 * Reactive startup data seeder that populates five illustrative demonstration products
 * into the MongoDB {@code products} collection only when the collection is empty.
 *
 * <p>All seeded entries are synthetic demonstration values for polyglot pricing and analytics previews.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ProductRepository productRepository;

    public DataSeeder(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Returns the five illustrative demonstration products used to seed an empty collection.
     */
    public static List<ProductDocument> createDemoProducts() {
        return List.of(
                new ProductDocument("prod-101", "Cloud Compute Plan", 1200.0, 1.45, 320),
                new ProductDocument("prod-102", "Enterprise License", 850.0, 1.30, 540),
                new ProductDocument("prod-103", "Analytics Add-on", 400.0, 1.15, 410),
                new ProductDocument("prod-104", "Managed Vector Store", 600.0, 1.60, 275),
                new ProductDocument("prod-105", "Edge API Gateway", 300.0, 1.10, 780)
        );
    }

    /**
     * Inserts the five demonstration products reactively only if {@code products} is empty.
     *
     * @return Mono emitting the count of newly inserted records (5 if seeded, 0 if skipped)
     */
    public Mono<Long> seedIfEmpty() {
        return productRepository.count()
                .flatMap(existingCount -> {
                    if (existingCount > 0) {
                        log.info("MongoDB 'products' collection already contains {} records; skipping demo seed.",
                                existingCount);
                        return Mono.just(0L);
                    }
                    List<ProductDocument> demoProducts = createDemoProducts();
                    log.info("MongoDB 'products' collection is empty; inserting {} demonstration product records.",
                            demoProducts.size());
                    return productRepository.saveAll(demoProducts)
                            .count()
                            .doOnSuccess(inserted -> log.info(
                                    "Seeded {} demonstration products into MongoDB 'polyglotmesh.products'.",
                                    inserted));
                });
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            seedIfEmpty()
                    .timeout(Duration.ofSeconds(3))
                    .onErrorResume(ex -> {
                        log.warn("Skipping MongoDB demonstration product seed on startup (database unreachable): {}",
                                ex.getMessage());
                        return Mono.just(0L);
                    })
                    .block(Duration.ofSeconds(5));
        } catch (RuntimeException ex) {
            log.warn("Skipping MongoDB demonstration product seed due to startup timeout/error: {}",
                    ex.getMessage());
        }
    }
}
