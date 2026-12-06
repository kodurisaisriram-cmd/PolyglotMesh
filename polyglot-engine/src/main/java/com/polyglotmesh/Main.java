package com.polyglotmesh;

import com.polyglotmesh.model.ProductRecord;
import com.polyglotmesh.service.MockMongoService;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        MockMongoService mongoService = new MockMongoService();

        // Query 1: db.products.find({})
        System.out.println("[Query 1] db.products.find({}):");
        printTable(mongoService.findAll());

        // Query 2: db.products.find({ category: "Compute" })
        System.out.println("[Query 2] db.products.find({ category: 'Compute' }):");
        printTable(mongoService.findByCategory("Compute"));

        // Query 3: db.products.find({ demand: { $gte: 1.30 } })
        System.out.println("[Query 3] db.products.find({ demand: { $gte: 1.30 } }):");
        printTable(mongoService.findHighDemandProducts(1.30));

        }

    private static void printTable(List<ProductRecord> records) {
        System.out.printf("  %-10s | %-22s | %-10s | %-8s | %-6s | %-5s%n",
                "ID", "PRODUCT", "CATEGORY", "PRICE", "DEMAND", "SALES");
        System.out.println("  -------------------------------------------------------------------------");
        for (ProductRecord p : records) {
            System.out.printf("  %-10s | %-22s | %-10s | $%-7.2f | %-6.2f | %-5d%n",
                    p.getId(), p.getProduct(), p.getCategory(), p.getPrice(), p.getDemand(), p.getSales());
        }
        System.out.println();
    }
}