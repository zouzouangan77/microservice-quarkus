package com.scalecore.product.dto;

import com.scalecore.product.entity.Product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// ProductResponse.java
public record ProductResponse(
    UUID        id,
    String      name,
    String      slug,
    String      description,
    BigDecimal  price,
    int         stock,
    boolean     inStock,
    String      categoryName,
    UUID        categoryId,
    Instant     createdAt
) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(
            p.id, p.name, p.slug, p.description,
            p.price, p.stock, p.stock > 0,
            p.category.name, p.category.id,
            p.createdAt
        );
    }
}