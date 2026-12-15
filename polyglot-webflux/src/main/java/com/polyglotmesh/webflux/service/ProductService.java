package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.exception.ResourceNotFoundException;
import com.polyglotmesh.webflux.model.ProductDocument;
import com.polyglotmesh.webflux.repository.ProductRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Reactive service providing read access to product records stored in MongoDB.
 */
@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Retrieves all product documents ordered deterministically by ID.
     */
    public Flux<ProductDocument> getAllProducts() {
        return productRepository.findAllByOrderByIdAsc();
    }

    /**
     * Retrieves a single product by ID or emits {@link ResourceNotFoundException} (HTTP 404).
     */
    public Mono<ProductDocument> getProductById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return Mono.error(new IllegalArgumentException("Product ID must not be empty"));
        }
        String cleanId = id.trim();
        return productRepository.findById(cleanId)
                .switchIfEmpty(Mono.error(new ResourceNotFoundException("Product not found with id: " + cleanId)));
    }

    /**
     * Counts the total number of product documents in the collection.
     */
    public Mono<Long> getProductCount() {
        return productRepository.count();
    }
}
