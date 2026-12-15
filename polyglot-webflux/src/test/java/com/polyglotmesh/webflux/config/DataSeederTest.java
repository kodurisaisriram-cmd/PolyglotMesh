package com.polyglotmesh.webflux.config;

import com.polyglotmesh.webflux.model.ProductDocument;
import com.polyglotmesh.webflux.repository.ProductRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.reactivestreams.Publisher;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataSeederTest {

    @Test
    @DisplayName("createDemoProducts provides five distinct demonstration products with valid attributes")
    void testCreateDemoProductsHasFiveRecords() {
        List<ProductDocument> products = DataSeeder.createDemoProducts();

        assertEquals(5, products.size());
        assertEquals("Cloud Compute Plan", products.get(0).getProduct());
        assertEquals("Enterprise License", products.get(1).getProduct());
        assertEquals("Analytics Add-on", products.get(2).getProduct());
        assertEquals("Managed Vector Store", products.get(3).getProduct());
        assertEquals("Edge API Gateway", products.get(4).getProduct());

        for (ProductDocument doc : products) {
            assertTrue(doc.getPrice() > 0);
            assertTrue(doc.getDemand() > 0);
            assertTrue(doc.getSales() > 0);
        }
    }

    @Test
    @DisplayName("seedIfEmpty inserts five products when empty and avoids duplicates on repeated startup")
    void testSeedIfEmptyIsIdempotent() {
        InMemoryProductRepository repository = new InMemoryProductRepository();
        DataSeeder seeder = new DataSeeder(repository);

        // First startup on empty collection -> inserts 5 records
        StepVerifier.create(seeder.seedIfEmpty())
                .expectNext(5L)
                .verifyComplete();
        assertEquals(5, repository.store.size());

        // Second startup on populated collection -> inserts 0 records and avoids duplicates
        StepVerifier.create(seeder.seedIfEmpty())
                .expectNext(0L)
                .verifyComplete();
        assertEquals(5, repository.store.size());
    }

    @Test
    @DisplayName("run catches unreachable MongoDB startup errors gracefully without crashing application startup")
    void testRunHandlesMongoErrorGracefully() {
        ProductRepository failingRepo = Mockito.mock(ProductRepository.class);
        Mockito.when(failingRepo.count()).thenReturn(Mono.error(new IllegalStateException("Connection refused")));

        DataSeeder seeder = new DataSeeder(failingRepo);
        seeder.run(new DefaultApplicationArguments());
        Mockito.verify(failingRepo).count();
    }

    private static final class InMemoryProductRepository implements ProductRepository {

        private final Map<String, ProductDocument> store = new LinkedHashMap<>();

        @Override
        public Flux<ProductDocument> findAllByOrderByIdAsc() {
            return Flux.fromIterable(store.values());
        }

        @Override
        public Mono<Long> count() {
            return Mono.just((long) store.size());
        }

        @Override
        public <S extends ProductDocument> Flux<S> saveAll(Iterable<S> entities) {
            return Flux.fromIterable(entities)
                    .doOnNext(entity -> store.put(entity.getId(), entity));
        }

        @Override public <S extends ProductDocument> Mono<S> insert(S entity) { throw new UnsupportedOperationException(); }
        @Override public <S extends ProductDocument> Flux<S> insert(Iterable<S> entities) { throw new UnsupportedOperationException(); }
        @Override public <S extends ProductDocument> Flux<S> insert(Publisher<S> entities) { throw new UnsupportedOperationException(); }
        @Override public <S extends ProductDocument> Mono<S> findOne(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends ProductDocument> Flux<S> findAll(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends ProductDocument> Flux<S> findAll(Example<S> example, Sort sort) { throw new UnsupportedOperationException(); }
        @Override public <S extends ProductDocument> Mono<Long> count(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends ProductDocument> Mono<Boolean> exists(Example<S> example) { throw new UnsupportedOperationException(); }
        @Override public <S extends ProductDocument, R, P extends Publisher<R>> P findBy(Example<S> example, Function<FluentQuery.ReactiveFluentQuery<S>, P> queryFunction) { throw new UnsupportedOperationException(); }
        @Override public Flux<ProductDocument> findAll(Sort sort) { throw new UnsupportedOperationException(); }
        @Override public <S extends ProductDocument> Mono<S> save(S entity) { throw new UnsupportedOperationException(); }
        @Override public <S extends ProductDocument> Flux<S> saveAll(Publisher<S> entityStream) { throw new UnsupportedOperationException(); }
        @Override public Mono<ProductDocument> findById(String s) { throw new UnsupportedOperationException(); }
        @Override public Mono<ProductDocument> findById(Publisher<String> id) { throw new UnsupportedOperationException(); }
        @Override public Mono<Boolean> existsById(String s) { throw new UnsupportedOperationException(); }
        @Override public Mono<Boolean> existsById(Publisher<String> id) { throw new UnsupportedOperationException(); }
        @Override public Flux<ProductDocument> findAll() { return Flux.fromIterable(store.values()); }
        @Override public Flux<ProductDocument> findAllById(Iterable<String> strings) { throw new UnsupportedOperationException(); }
        @Override public Flux<ProductDocument> findAllById(Publisher<String> idStream) { throw new UnsupportedOperationException(); }
        @Override public Mono<Void> deleteById(String s) { throw new UnsupportedOperationException(); }
        @Override public Mono<Void> deleteById(Publisher<String> id) { throw new UnsupportedOperationException(); }
        @Override public Mono<Void> delete(ProductDocument entity) { throw new UnsupportedOperationException(); }
        @Override public Mono<Void> deleteAllById(Iterable<? extends String> strings) { throw new UnsupportedOperationException(); }
        @Override public Mono<Void> deleteAll(Iterable<? extends ProductDocument> entities) { throw new UnsupportedOperationException(); }
        @Override public Mono<Void> deleteAll(Publisher<? extends ProductDocument> entityStream) { throw new UnsupportedOperationException(); }
        @Override public Mono<Void> deleteAll() { store.clear(); return Mono.empty(); }
    }
}
