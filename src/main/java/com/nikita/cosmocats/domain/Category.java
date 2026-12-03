package com.nikita.cosmocats.domain;

import java.util.UUID;

public class Category {
    private String id = UUID.randomUUID().toString();
    private String name;

    public Category(String name) {
        setName(name);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category name must not be blank");
        }
        this.name = name.trim();
    }
}