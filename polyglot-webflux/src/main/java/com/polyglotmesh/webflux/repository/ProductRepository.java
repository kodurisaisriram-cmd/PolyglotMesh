package com.polyglotmesh.webflux.repository;

import com.polyglotmesh.webflux.model.ProductDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

/**
 * Non-blocking Reactive MongoDB repository for the {@code products} collection.
 */
@Repository
public interface ProductRepository extends ReactiveMongoRepository<ProductDocument, String> {

    /**
     * Streams all product documents sorted deterministically by ID.
     */
    Flux<ProductDocument> findAllByOrderByIdAsc();
}
