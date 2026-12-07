
package com.polyglotmesh.service;

import com.polyglotmesh.model.ExecutionResponse;
import com.polyglotmesh.model.ProductRecord;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProductDataBindingService {

    private final MockMongoService mongoService;
    private final PolyglotExecutionService executionService;

    public ProductDataBindingService(
            MockMongoService mongoService,
            PolyglotExecutionService executionService) {

        this.mongoService = mongoService;
        this.executionService = executionService;
    }

    /**
     * Fetches products from Mock MongoDB and passes them
     * directly to Python through GraalVM memory bindings.
     */
    public ExecutionResponse runDynamicPricingAnalysis() {

        // Step 1: Fetch products from mock MongoDB.
        List<ProductRecord> products = mongoService.findAll();

        // Step 2: Convert ProductRecord objects into Java Maps.
        List<Map<String, Object>> productMaps = new ArrayList<>();

        for (ProductRecord product : products) {
            productMaps.add(product.toMap());
        }

        // Step 3: Prepare the data-binding object.
        Map<String, Object> bindings = new HashMap<>();
        bindings.put("products", productMaps);

        // Step 4: Python processes the Java data directly.
        String pythonCode = """
                products = contextData.get("products")

                total_revenue = 0.0

                print("DYNAMIC PRODUCT PRICING ANALYSIS")
                print("---------------------------------------------")
                print(f"{'PRODUCT':25} {'OLD PRICE':12} {'NEW PRICE':12} {'SALES':8}")
                print("---------------------------------------------")

                for i in range(products.size()):

                    product = products.get(i)

                    name = str(product.get("product"))
                    price = float(product.get("price"))
                    demand = float(product.get("demand"))
                    sales = int(product.get("sales"))

                    # Increase or decrease price based on demand.
                    adjusted_price = price * (
                        1 + (demand - 1) * 0.10
                    )

                    revenue = adjusted_price * sales
                    total_revenue += revenue

                    print(
                        f"{name:25} "
                        f"${price:<11.2f} "
                        f"${adjusted_price:<11.2f} "
                        f"{sales:<8}"
                    )

                print("---------------------------------------------")
                print(f"Total Projected Revenue: ${total_revenue:.2f}")
                print(f"Products Processed: {products.size()}")
                print("Python analysis completed successfully!")
                """;

        // Step 5: Execute Python inside GraalVM.
        return executionService.executeWithData(
                "python",
                pythonCode,
                bindings,
                45000
        );
    }
}
