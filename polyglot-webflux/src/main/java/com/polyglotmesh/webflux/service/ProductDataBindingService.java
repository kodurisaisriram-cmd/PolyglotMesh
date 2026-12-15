package com.polyglotmesh.webflux.service;

import com.polyglotmesh.webflux.config.PolyglotEngineProperties;
import com.polyglotmesh.webflux.dto.DataExecutionRequest;
import com.polyglotmesh.webflux.dto.DataExecutionResponse;
import com.polyglotmesh.webflux.model.ProductDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Coordinates reactive MongoDB product retrieval with zero-serialization GraalVM
 * memory sharing via {@link ExecutionService#executeWithData(String, String, Map, long)}.
 */
@Service
public class ProductDataBindingService {

    private static final Logger log = LoggerFactory.getLogger(ProductDataBindingService.class);

    private final ProductService productService;
    private final ExecutionService executionService;
    private final PolyglotEngineProperties properties;

    public ProductDataBindingService(ProductService productService,
                                     ExecutionService executionService,
                                     PolyglotEngineProperties properties) {
        this.productService = productService;
        this.executionService = executionService;
        this.properties = properties;
    }

    /**
     * Converts a MongoDB {@link ProductDocument} into a mutable Java {@link Map} without intermediate JSON
     * serialization, exposing {@code product}, {@code basePrice}, {@code demandFactor}, and {@code sales}.
     */
    public Map<String, Object> toMutableDataMap(ProductDocument doc) {
        Map<String, Object> dataMap = new LinkedHashMap<>();
        dataMap.put("id", doc.getId());
        dataMap.put("product", doc.getProduct());
        dataMap.put("basePrice", doc.getPrice());
        dataMap.put("demandFactor", doc.getDemand());
        dataMap.put("sales", doc.getSales());
        return dataMap;
    }

    /**
     * Loads the requested product from MongoDB, binds it into a shared Java Map as {@code contextData},
     * executes the script off the Netty event loop via GraalVM, and returns the execution summary plus mutated map.
     */
    public Mono<DataExecutionResponse> executeWithProductData(DataExecutionRequest request) {
        long timeoutMs = request.getTimeoutMs() != null
                ? request.getTimeoutMs()
                : properties.getDefaultTimeoutMs();

        return productService.getProductById(request.getProductId())
                .flatMap(product -> {
                    Map<String, Object> mutableBindings = toMutableDataMap(product);
                    log.info("Executing {} script with in-memory bindings for product '{}' (id: '{}')",
                            request.getLanguage(), product.getProduct(), product.getId());

                    return executionService.executeWithData(
                                    request.getLanguage(),
                                    request.getCode(),
                                    mutableBindings,
                                    timeoutMs)
                            .map(execDto -> {
                                DataExecutionResponse.ExecutionSummary summary =
                                        new DataExecutionResponse.ExecutionSummary(
                                                execDto.isSuccess(),
                                                execDto.getLanguage(),
                                                execDto.getOutput(),
                                                execDto.getError(),
                                                execDto.getExecutionTimeMs()
                                        );
                                Map<String, Object> resultData = execDto.getContextData() != null
                                        ? execDto.getContextData()
                                        : mutableBindings;
                                return new DataExecutionResponse(summary, resultData);
                            });
                });
    }
}
