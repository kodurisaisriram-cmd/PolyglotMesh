package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.config.PolyglotEngineProperties;
import com.polyglotmesh.webflux.dto.ScriptRequestDto;
import com.polyglotmesh.webflux.exception.ResourceNotFoundException;
import com.polyglotmesh.webflux.model.ScriptDocument;
import com.polyglotmesh.webflux.repository.ScriptRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.reactivestreams.Publisher;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScriptServiceTest {

    private InMemoryScriptRepository repository;
    private ScriptService scriptService;

    @BeforeEach
    void setUp() {
        repository = new InMemoryScriptRepository();
        LanguageService languageService = new LanguageService(new PolyglotEngineProperties());
        scriptService = new ScriptService(repository, languageService);
    }

    @Test
    @DisplayName("createScript sets timestamps, trims name, and normalizes language alias")
    void testCreateScriptNormalizesAndSetsTimestamps() {
        ScriptRequestDto request = new ScriptRequestDto("  Pricing Engine  ", "py", "print(10)");

        StepVerifier.create(scriptService.createScript(request))
                .assertNext(saved -> {
                    assertNotNull(saved.getId());
                    assertEquals("Pricing Engine", saved.getName());
                    assertEquals("python", saved.getLanguage());
                    assertEquals("print(10)", saved.getCode());
                    assertNotNull(saved.getCreatedAt());
                    assertNotNull(saved.getUpdatedAt());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("updateScript preserves original createdAt while advancing updatedAt")
    void testUpdateScriptPreservesCreatedAt() {
        Instant originalCreated = Instant.parse("2026-12-10T10:00:00Z");
        ScriptDocument seed = new ScriptDocument(
                "s-1", "Old Name", "python", "print(1)", originalCreated, originalCreated);
        repository.store.put("s-1", seed);

        ScriptRequestDto update = new ScriptRequestDto("New Name", "js", "console.log(2);");

        StepVerifier.create(scriptService.updateScript("s-1", update))
                .assertNext(updated -> {
                    assertEquals("s-1", updated.getId());
                    assertEquals("New Name", updated.getName());
                    assertEquals("javascript", updated.getLanguage());
                    assertEquals("console.log(2);", updated.getCode());
                    assertEquals(originalCreated, updated.getCreatedAt());
                    assertTrue(updated.getUpdatedAt().isAfter(originalCreated));
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("getAllScripts returns entries sorted by latest updatedAt descending")
    void testListScriptsSortedByLatestUpdate() {
        Instant older = Instant.parse("2026-12-10T10:00:00Z");
        Instant newer = Instant.parse("2026-12-12T10:00:00Z");
        repository.store.put("s-1", new ScriptDocument("s-1", "Older", "python", "print(1)", older, older));
        repository.store.put("s-2", new ScriptDocument("s-2", "Newer", "javascript", "console.log(2)", older, newer));

        StepVerifier.create(scriptService.getAllScripts())
                .assertNext(first -> assertEquals("s-2", first.getId()))
                .assertNext(second -> assertEquals("s-1", second.getId()))
                .verifyComplete();
    }

    @Test
    @DisplayName("Missing script ID emits ResourceNotFoundException on get, update, and delete")
    void testMissingScriptThrowsResourceNotFound() {
        StepVerifier.create(scriptService.getScriptById("missing-id"))
                .expectError(ResourceNotFoundException.class)
                .verify();

        StepVerifier.create(scriptService.updateScript("missing-id", new ScriptRequestDto("A", "python", "print(1)")))
                .expectError(ResourceNotFoundException.class)
                .verify();

        StepVerifier.create(scriptService.deleteScript("missing-id"))
                .expectError(ResourceNotFoundException.class)
                .verify();
    }

    private static final class InMemoryScriptRepository implements ScriptRepository {

        private final Map<String, ScriptDocument> store = new LinkedHashMap<>();

        @Override
        public Flux<ScriptDocument> findAllByOrderByUpdatedAtDesc() {
            return Flux.fromStream(
                    store.values().stream()
                            .sorted(Comparator.comparing(ScriptDocument::getUpdatedAt).reversed())
            );
        }

        @Override
        public <S extends ScriptDocument> Mono<S> save(S entity) {
            if (entity.getId() == null) {
                entity.setId("script-" + UUID.randomUUID());
            }
            store.put(entity.getId(), entity);
            return Mono.just(entity);
        }

        @Override
        public Mono<ScriptDocument> findById(String id) {
            return Mono.justOrEmpty(store.get(id));
        }

        @Override
        public Mono<Void> delete(ScriptDocument entity) {
            store.remove(entity.getId());
            return Mono.empty();
        }

        @Override public <S extends ScriptDocument> Flux<S> saveAll(Iterable<S> entities) { throw new UnsupportedOperationException(); }
        @Override public <S extends ScriptDocument> Flux<S> saveAll(Publisher<S> entityStream) { throw new UnsupportedOperationException(); }
        @Override public Mono<ScriptDocument> findById(Publisher<String> id) { throw new UnsupportedOperationException(); }
        @Override public Mono<Boolean> existsById(String s) { throw new UnsupportedOperationException(); }
        @Override public Mono<Boolean> existsById(Publisher<String> id) { throw new UnsupportedOperationException(); }
        @Override public Flux<ScriptDocument> findAll() { return Flux.fromIterable(store.values()); }
        @Override public Flux<ScriptDocument> findAllById(Iterable<String> strings) { throw new UnsupportedOperationException(); }
        @Override public Flux<ScriptDocument> findAllById(Publisher<String> idStream) { throw new UnsupportedOperationException(); }
        @Override public Mono<Long> count() { return Mono.just((long) store.size()); }
        @Override public Mono<Void> deleteById(String s) { store.remove(s); return Mono.empty(); }
        @Override public Mono<Void> deleteById(Publisher<String> id) { throw new UnsupportedOperationException(); }
        @Override public Mono<Void> deleteAllById(Iterable<? extends String> strings) { throw new UnsupportedOperationException(); }
        @Override public Mono<Void> deleteAll(Iterable<? extends ScriptDocument> entities) { throw new UnsupportedOperationException(); }
        @Override public Mono<Void> deleteAll(Publisher<? extends ScriptDocument> entityStream) { throw new UnsupportedOperationException(); }
        @Override public Mono<Void> deleteAll() { store.clear(); return Mono.empty(); }
        @Override public <S extends ScriptDocument> Mono<S> insert(S entity) { throw new UnsupportedOperationException(); }
        @Override public <S extends ScriptDocument> Flux<S> insert(Iterable<S> entities) { throw new UnsupportedOperationException(); }
        @Override public <S extends ScriptDocument> Flux<S> insert(Publisher<S> entities) { throw new UnsupportedOperationException(); }
        @Override public <S extends ScriptDocument> Mono<S> findOne(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends ScriptDocument> Flux<S> findAll(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends ScriptDocument> Flux<S> findAll(Example<S> example, Sort sort) { throw new UnsupportedOperationException(); }
        @Override public <S extends ScriptDocument> Mono<Long> count(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends ScriptDocument> Mono<Boolean> exists(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends ScriptDocument, R, P extends Publisher<R>> P findBy(Example<S> example, Function<FluentQuery.ReactiveFluentQuery<S>, P> queryFunction) { throw new UnsupportedOperationException(); }
        @Override public Flux<ScriptDocument> findAll(Sort sort) { throw new UnsupportedOperationException(); }
    }
}
