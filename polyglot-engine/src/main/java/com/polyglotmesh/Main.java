
package com.polyglotmesh;

import com.polyglotmesh.model.ExecutionResponse;
import com.polyglotmesh.service.MockMongoService;
import com.polyglotmesh.service.PolyglotExecutionService;
import com.polyglotmesh.service.ProductDataBindingService;

public class Main {

    public static void main(String[] args) {

        // Step 1: Initialize mock MongoDB.
        MockMongoService mongoService = new MockMongoService();

        // Step 2: Initialize GraalVM execution service.
        PolyglotExecutionService executionService =
                new PolyglotExecutionService();

        // Step 3: Initialize data-binding service.
        ProductDataBindingService bindingService =
                new ProductDataBindingService(
                        mongoService,
                        executionService
                );

        System.out.println("\n[1] Fetching products from Mock MongoDB...");
        System.out.println(
                "Products fetched: " + mongoService.findAll().size()
        );

        System.out.println("\n[2] Passing Java data to GraalVM Python...");
        System.out.println("Transfer method: In-memory Java Map");
        System.out.println("JSON serialization: Not used");

        System.out.println("\n[3] Running Python analytics...\n");

        // Step 4: Execute Python analysis.
        ExecutionResponse response =
                bindingService.runDynamicPricingAnalysis();

        // Step 5: Display the result.
        System.out.println("\n=================================================");

        if (response.isSuccess()) {

            System.out.println("   DATA BINDING EXECUTION SUCCESSFUL");
            System.out.println("=================================================");
            System.out.println(response.getOutput());

        } else {

            System.out.println("   DATA BINDING EXECUTION FAILED");
            System.out.println("=================================================");
            System.out.println("Error: " + response.getError());
        }

        System.out.println("\nExecution Time: "
                + response.getExecutionTimeMs() + " ms");
    }
}
