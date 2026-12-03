package com.nikita.cosmocats.domain;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Order {
    private String id = UUID.randomUUID().toString();
    private final List<Product> products;
    private final BigDecimal totalSum;

    public Order(List<Product> products) {
        if (products == null || products.isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one product");
        }
        for (Product product : products) {
            if (product == null || product.getPrice() == null || product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Every ordered product must have a positive price");
            }
        }
        this.products = List.copyOf(products);
        this.totalSum = this.products.stream()
                .map(Product::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public List<Product> getProducts() { return Collections.unmodifiableList(products); }
    public BigDecimal getTotalSum() { return totalSum; }
}