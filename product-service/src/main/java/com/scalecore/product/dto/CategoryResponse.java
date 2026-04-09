package com.scalecore.product.dto;

import com.scalecore.product.entity.Category;

import java.util.UUID;

// CategoryResponse.java
public record CategoryResponse(
    UUID   id,
    String name,
    String slug
) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(
            c.id, c.name, c.slug
        );
    }
}