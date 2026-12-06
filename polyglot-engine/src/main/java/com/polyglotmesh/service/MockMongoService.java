package com.polyglotmesh.service;

import com.polyglotmesh.model.ProductRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Simulates MongoDB queries against the "products" collection
 * so scripts can pull structured enterprise data via Java without external DB setup.
 */
public class MockMongoService {

    private final List<ProductRecord> productsCollection = new ArrayList<>();

    public MockMongoService() {
        seedProducts();
    }

    private void seedProducts() {
        productsCollection.add(new ProductRecord("prod-101", "Cloud GPU Cluster", "Compute", 1200.0, 1.45, 320));
        productsCollection.add(new ProductRecord("prod-102", "Enterprise AI License", "Software", 850.0, 1.30, 540));
        productsCollection.add(new ProductRecord("prod-103", "Edge Runtime Node", "Compute", 400.0, 0.95, 190));
        productsCollection.add(new ProductRecord("prod-104", "Managed Vector DB", "Database", 600.0, 1.60, 410));
        productsCollection.add(new ProductRecord("prod-105", "API Gateway Pro", "Networking", 300.0, 1.10, 780));
    }

    // Equivalent to: db.products.find({})
    public List<ProductRecord> findAll() {
        return new ArrayList<>(productsCollection);
    }

    // Equivalent to: db.products.findOne({ _id: id })
    public Optional<ProductRecord> findById(String id) {
        return productsCollection.stream()
                .filter(p -> p.getId().equalsIgnoreCase(id))
                .findFirst();
    }

    // Equivalent to: db.products.find({ category: category })
    public List<ProductRecord> findByCategory(String category) {
        return productsCollection.stream()
                .filter(p -> p.getCategory().equalsIgnoreCase(category))
                .collect(Collectors.toList());
    }

    // Equivalent to: db.products.find({ demand: { $gte: minDemand } })
    public List<ProductRecord> findHighDemandProducts(double minDemand) {
        return productsCollection.stream()
                .filter(p -> p.getDemand() >= minDemand)
                .collect(Collectors.toList());
    }
}