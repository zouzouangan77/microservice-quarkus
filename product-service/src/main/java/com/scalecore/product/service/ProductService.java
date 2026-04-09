package com.scalecore.product.service;

import com.scalecore.product.dto.CategoryResponse;
import com.scalecore.product.dto.PagedResponse;
import com.scalecore.product.dto.ProductRequest;
import com.scalecore.product.dto.ProductResponse;
import com.scalecore.product.dto.ProductSearchParams;
import com.scalecore.product.entity.Category;
import com.scalecore.product.entity.Product;
import com.scalecore.product.entity.StockMovement;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;

import io.quarkus.panache.common.Page;

import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class ProductService {

    // ---- Lecture publique ----

    @Transactional
    public PagedResponse<ProductResponse> search(ProductSearchParams p) {
        int size = Math.min(Math.max(1, p.size), 100);
        int page = Math.max(0, p.page);

        var query = Product.search(p.query, p.categoryId,
                                   p.minPrice, p.maxPrice, p.inStockOnly);
        long total = query.count();

        List<ProductResponse> data = query.page(Page.of(page, size)).list()
            .stream().map(item -> ProductResponse.from((Product) item)).toList();

        return PagedResponse.of(data, total, page, size);
    }

    @Transactional
    public ProductResponse getBySlug(String slug) {
        return Product.<Product>find("slug = ?1 AND active = true", slug)
            .firstResultOptional()
            .map(ProductResponse::from)
            .orElseThrow(() -> new NotFoundException("Produit introuvable : " + slug));
    }

    @Transactional
    public ProductResponse getById(UUID id) {
        return Product.<Product>findByIdOptional(id)
            .filter(p -> p.active)
            .map(ProductResponse::from)
            .orElseThrow(() -> new NotFoundException("Produit introuvable : " + id));
    }

    @Transactional
    public List<CategoryResponse> getCategories() {
        return Category.findRoots().stream()
            .map(CategoryResponse::from)
            .toList();
    }

    // ---- Écriture admin ----

    @Transactional
    public ProductResponse create(ProductRequest req) {
        Category cat = Category.<Category>findByIdOptional(req.categoryId)
            .orElseThrow(() -> new NotFoundException("Catégorie introuvable"));

        var p = new Product();
        p.name        = req.name.trim();
        p.slug        = slugify(req.name);
        p.description = req.description;
        p.price       = req.price;
        p.stock       = req.initialStock;
        p.category    = cat;
        p.persist();

        if (req.initialStock > 0) {
            StockMovement.record(p, req.initialStock, "INITIAL_STOCK", null);
        }
        return ProductResponse.from(p);
    }

    @Transactional
    public ProductResponse update(UUID id, ProductRequest req) {
        Product p = Product.<Product>findByIdOptional(id)
            .orElseThrow(() -> new NotFoundException("Produit introuvable"));

        if (req.name        != null) { p.name = req.name.trim(); p.slug = slugify(req.name); }
        if (req.description != null) p.description = req.description;
        if (req.price       != null) p.price = req.price;
        if (req.categoryId  != null) {
            p.category = Category.<Category>findByIdOptional(req.categoryId)
                .orElseThrow(() -> new NotFoundException("Catégorie introuvable"));
        }
        // Dirty tracking Panache — pas besoin de merge()
        return ProductResponse.from(p);
    }

    @Transactional
    public void delete(UUID id) {
        Product p = Product.<Product>findByIdOptional(id)
            .orElseThrow(() -> new NotFoundException("Produit introuvable"));
        p.active = false; // soft delete
    }

    // Génère un slug URL-friendly depuis le nom
    private String slugify(String name) {
        return name.toLowerCase()
            .replaceAll("[àáâãäå]", "a").replaceAll("[èéêë]", "e")
            .replaceAll("[ìíîï]", "i").replaceAll("[òóôõö]", "o")
            .replaceAll("[ùúûü]", "u").replaceAll("[ç]", "c")
            .replaceAll("[^a-z0-9]", "-")
            .replaceAll("-{2,}", "-")
            .replaceAll("^-|-$", "");
    }
}