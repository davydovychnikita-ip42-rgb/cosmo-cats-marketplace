package com.nikita.cosmocats.service;

import com.nikita.cosmocats.domain.Product;
import com.nikita.cosmocats.exception.DuplicateProductNameException;
import com.nikita.cosmocats.exception.ProductNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ProductService {
    private final Map<String, Product> productDatabase = new ConcurrentHashMap<>();

    public Product createProduct(Product product) {
        boolean duplicate = productDatabase.values().stream()
                .anyMatch(existing -> existing.getName().equalsIgnoreCase(product.getName()));
        if (duplicate) {
            throw new DuplicateProductNameException(product.getName());
        }
        productDatabase.put(product.getId(), product);
        return product;
    }

    public List<Product> getAllProducts(int page, int size) {
        return productDatabase.values().stream()
                .sorted(Comparator.comparing(Product::getId))
                .skip((long) page * size)
                .limit(size)
                .toList();
    }

    public Product getProductById(String id) {
        Product product = productDatabase.get(id);
        if (product == null) {
            throw new ProductNotFoundException(id);
        }
        return product;
    }

    public Product updateProduct(String id, Product updated) {
        Product existing = getProductById(id);
        boolean duplicate = productDatabase.values().stream()
                .anyMatch(p -> !p.getId().equals(id) && p.getName().equalsIgnoreCase(updated.getName()));
        if (duplicate) {
            throw new DuplicateProductNameException(updated.getName());
        }
        existing.setName(updated.getName());
        existing.setPrice(updated.getPrice());
        return existing;
    }

    public void deleteProduct(String id) {
        if (productDatabase.remove(id) == null) {
            throw new ProductNotFoundException(id);
        }
    }

    public long count() {
        return productDatabase.size();
    }
}