package com.polyglotmesh.webflux.controller;

import com.polyglotmesh.webflux.model.ProductDocument;
import com.polyglotmesh.webflux.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * Reactive REST Controller exposing the MongoDB demonstration product dataset preview API.
 */
@RestController
public class ProductDataController {

    private static final Logger log = LoggerFactory.getLogger(ProductDataController.class);

    private final ProductService productService;

    public ProductDataController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * Streams all demonstration product records from MongoDB {@code polyglotmesh.products}.
     * Supports both versioned (/api/v1/data/products) and canonical (/api/data/products) paths.
     */
    @GetMapping({"/api/v1/data/products", "/api/data/products"})
    public Flux<ProductDocument> getProducts() {
        log.debug("Received request to preview MongoDB products dataset");
        return productService.getAllProducts();
    }
}
