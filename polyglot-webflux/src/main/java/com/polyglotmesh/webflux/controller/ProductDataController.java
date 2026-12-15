package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.dto.DataExecutionRequest;
import com.polyglotmesh.webflux.dto.DataExecutionResponse;
import com.polyglotmesh.webflux.model.ProductDocument;
import com.polyglotmesh.webflux.service.ProductDataBindingService;
import com.polyglotmesh.webflux.service.ProductService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Reactive REST Controller exposing MongoDB product dataset previews and zero-serialization
 * MongoDB-to-Java-to-Python/JS data binding execution endpoints.
 */
@RestController
public class ProductDataController {

    private static final Logger log = LoggerFactory.getLogger(ProductDataController.class);

    private final ProductService productService;
    private final ProductDataBindingService productDataBindingService;

    @Autowired
    public ProductDataController(ProductService productService,
                                 ProductDataBindingService productDataBindingService) {
        this.productService = productService;
        this.productDataBindingService = productDataBindingService;
    }

    /**
     * Convenience constructor preserving Day 3 unit test compatibility if needed.
     */
    public ProductDataController(ProductService productService) {
        this(productService, null);
    }

    /**
     * Streams all demonstration product records from MongoDB {@code polyglotmesh.products}.
     */
    @GetMapping({"/api/v1/data/products", "/api/data/products"})
    public Flux<ProductDocument> getProducts() {
        log.debug("Received request to preview MongoDB products dataset");
        return productService.getAllProducts();
    }

    /**
     * Loads the target product from MongoDB into a Java Map passed directly to GraalVM {@code executeWithData}
     * without intermediate JSON serialization, returning both execution status and {@code mutatedData}.
     */
    @PostMapping({"/api/v1/data/execute", "/api/data/execute"})
    public Mono<ResponseEntity<DataExecutionResponse>> executeWithData(
            @Valid @RequestBody DataExecutionRequest request) {
        log.debug("Received data-bound execution request for productId='{}', language='{}'",
                request.getProductId(), request.getLanguage());
        if (productDataBindingService == null) {
            return Mono.error(new IllegalStateException("ProductDataBindingService is not configured"));
        }
        return productDataBindingService.executeWithProductData(request)
                .map(ResponseEntity::ok);
    }
}
