package com.scalecore.product.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.UUID;

import io.quarkus.panache.common.Sort;


// Product.java
@Entity
@Table(name = "products",
       indexes = {
           @Index(columnList = "category_id"),
           @Index(columnList = "slug", unique = true),
           @Index(columnList = "active, stock") // index composite pour les requêtes courantes
       })
public class Product extends PanacheEntityBase {

    @Id @GeneratedValue
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id", nullable = false)
    public Category category;

    @Column(nullable = false)
    public String name;

    @Column(nullable = false, unique = true)
    public String slug;

    @Column(length = 2000)
    public String description;

    @Column(nullable = false, precision = 10, scale = 2)
    public BigDecimal price;

    @Column(nullable = false)
    public int stock = 0;

    public boolean active = true;

    @Column(updatable = false)
    public Instant createdAt = Instant.now();

    public Instant updatedAt = Instant.now();

    // ---- Finders Panache ----

    // Recherche full-text basique — en prod, préférer PostgreSQL FTS ou Elasticsearch
    public static PanacheQuery<Product> search(String q, UUID categoryId,
                                                BigDecimal minPrice, BigDecimal maxPrice,
                                                boolean inStockOnly) {
        var sb = new StringBuilder("active = true");
        var params = new HashMap<String, Object>();

        if (q != null && !q.isBlank()) {
            sb.append(" AND (lower(name) LIKE :q OR lower(description) LIKE :q)");
            params.put("q", "%" + q.toLowerCase() + "%");
        }
        if (categoryId != null) {
            sb.append(" AND category.id = :cat");
            params.put("cat", categoryId);
        }
        if (minPrice != null) {
            sb.append(" AND price >= :min");
            params.put("min", minPrice);
        }
        if (maxPrice != null) {
            sb.append(" AND price <= :max");
            params.put("max", maxPrice);
        }
        if (inStockOnly) {
            sb.append(" AND stock > 0");
        }
        return find(sb.toString(), Sort.by("name"), params);
    }

    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }
}
