package com.scalecore.product.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;



// Category.java — arbre auto-référencé
@Entity
@Table(name = "categories")
public class Category extends PanacheEntityBase {

    @Id @GeneratedValue
    public UUID id;

    @Column(nullable = false, unique = true)
    public String name;

    @Column(nullable = false, unique = true)
    public String slug;          // ex: "electronique", "smartphones"

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    public Category parent;      // null = catégorie racine

    @OneToMany(mappedBy = "parent", fetch = FetchType.LAZY)
    public List<Category> children = new ArrayList<>();

    public boolean active = true;

    public static List<Category> findRoots() {
        return list("parent IS NULL AND active = true ORDER BY name");
    }

    public static Optional<Category> findBySlug(String slug) {
        return find("slug", slug).firstResultOptional();
    }
}

