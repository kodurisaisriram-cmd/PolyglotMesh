package com.polyglotmesh.model;

import java.util.HashMap;
import java.util.Map;

public class ProductRecord {
    private String id;
    private String product;
    private String category;
    private double price;
    private double demand;
    private int sales;

    public ProductRecord() {}

    public ProductRecord(String id, String product, String category, double price, double demand, int sales) {
        this.id = id;
        this.product = product;
        this.category = category;
        this.price = price;
        this.demand = demand;
        this.sales = sales;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getProduct() { return product; }
    public void setProduct(String product) { this.product = product; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public double getDemand() { return demand; }
    public void setDemand(double demand) { this.demand = demand; }

    public int getSales() { return sales; }
    public void setSales(int sales) { this.sales = sales; }

    /**
     * Converts this record into a mutable HashMap for zero-serialization
     * GraalVM memory sharing with Python/JS.
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("product", product);
        map.put("category", category);
        map.put("price", price);
        map.put("demand", demand);
        map.put("sales", sales);
        return map;
    }
}