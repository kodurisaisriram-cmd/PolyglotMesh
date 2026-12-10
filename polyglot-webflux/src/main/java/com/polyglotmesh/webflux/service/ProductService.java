package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.model.ProductDocument;
import com.polyglotmesh.webflux.repository.ProductRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Reactive service providing read access to demonstration product records stored in MongoDB.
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
     * Counts the total number of product documents in the collection.
     */
    public Mono<Long> getProductCount() {
        return productRepository.count();
    }
}
