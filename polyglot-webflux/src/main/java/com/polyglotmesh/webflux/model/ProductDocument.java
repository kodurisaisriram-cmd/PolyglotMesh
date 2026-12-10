package com.polyglotmesh.webflux.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Reactive MongoDB document representing an enterprise product record
 * stored in the {@code products} collection of the {@code polyglotmesh} database.
 *
 * <p>Seeded records are illustrative demonstration data for polyglot data binding previews.
 */
@Document(collection = "products")
public class ProductDocument {

    @Id
    private String id;
    private String product;
    private double price;
    private double demand;
    private int sales;

    public ProductDocument() {
    }

    public ProductDocument(String id, String product, double price, double demand, int sales) {
        this.id = id;
        this.product = product;
        this.price = price;
        this.demand = demand;
        this.sales = sales;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getProduct() {
        return product;
    }

    public void setProduct(String product) {
        this.product = product;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public double getDemand() {
        return demand;
    }

    public void setDemand(double demand) {
        this.demand = demand;
    }

    public int getSales() {
        return sales;
    }

    public void setSales(int sales) {
        this.sales = sales;
    }

    @Override
    public String toString() {
        return "ProductDocument{" +
                "id='" + id + '\'' +
                ", product='" + product + '\'' +
                ", price=" + price +
                ", demand=" + demand +
                ", sales=" + sales +
                '}';
    }
}
