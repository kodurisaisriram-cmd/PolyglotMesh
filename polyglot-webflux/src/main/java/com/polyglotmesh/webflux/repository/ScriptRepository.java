package com.polyglotmesh.webflux.repository;

import com.polyglotmesh.webflux.model.ScriptDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

/**
 * Non-blocking Reactive MongoDB repository for the {@code scripts} collection.
 */
@Repository
public interface ScriptRepository extends ReactiveMongoRepository<ScriptDocument, String> {

    /**
     * Returns all saved scripts ordered by most recent update descending.
     */
    Flux<ScriptDocument> findAllByOrderByUpdatedAtDesc();
}
