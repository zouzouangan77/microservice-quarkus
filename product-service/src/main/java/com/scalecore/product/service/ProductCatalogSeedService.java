package com.scalecore.product.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scalecore.product.entity.Category;
import com.scalecore.product.entity.Product;
import com.scalecore.product.entity.StockMovement;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@ApplicationScoped
public class ProductCatalogSeedService {

    private static final Logger LOG = Logger.getLogger(ProductCatalogSeedService.class);

    @ConfigProperty(name = "app.seed.catalog.enabled", defaultValue = "true")
    boolean enabled;

    @ConfigProperty(name = "app.seed.catalog.file", defaultValue = "seed/product-catalog.json")
    String seedFile;

    @Inject
    ObjectMapper objectMapper;

    void onStart(@Observes StartupEvent ignored) {
        if (!enabled) {
            LOG.info("Product catalog seed disabled");
            return;
        }
        seedCatalog();
    }

    @Transactional
    void seedCatalog() {
        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream(seedFile)) {
            if (in == null) {
                LOG.warnf("Product catalog seed file not found on classpath: %s", seedFile);
                return;
            }

            SeedCatalog payload = objectMapper.readValue(in, SeedCatalog.class);
            List<SeedCategory> categories = payload == null || payload.categories == null ? List.of() : payload.categories;
            List<SeedProduct> products = payload == null || payload.products == null ? List.of() : payload.products;

            Map<String, Category> bySlug = new HashMap<>();
            int categoriesCreated = 0;
            int productsCreated = 0;

            for (SeedCategory item : categories) {
                if (item == null || isBlank(item.slug) || isBlank(item.name)) {
                    continue;
                }

                String slug = normalized(item.slug);
                Category category = Category.findBySlug(slug).orElseGet(Category::new);
                boolean isNew = category.id == null;

                category.slug = slug;
                category.name = item.name.trim();
                category.active = item.active == null || item.active;

                if (!isBlank(item.parentSlug)) {
                    String parentSlug = normalized(item.parentSlug);
                    Category parent = bySlug.get(parentSlug);
                    if (parent == null) {
                        parent = Category.findBySlug(parentSlug).orElse(null);
                    }
                    category.parent = parent;
                } else {
                    category.parent = null;
                }

                if (isNew) {
                    category.persist();
                    categoriesCreated++;
                }

                bySlug.put(slug, category);
            }

            for (SeedProduct item : products) {
                if (item == null || isBlank(item.slug) || isBlank(item.name) || isBlank(item.categorySlug) || item.price == null) {
                    continue;
                }

                String slug = normalized(item.slug);
                String categorySlug = normalized(item.categorySlug);
                Category category = bySlug.get(categorySlug);
                if (category == null) {
                    category = Category.findBySlug(categorySlug).orElse(null);
                }
                if (category == null) {
                    LOG.warnf("Skipping seeded product '%s': unknown category '%s'", slug, categorySlug);
                    continue;
                }

                Product product = Product.<Product>find("slug", slug).firstResultOptional().orElseGet(Product::new);
                boolean isNew = product.id == null;

                int previousStock = product.stock;
                product.slug = slug;
                product.name = item.name.trim();
                product.description = item.description;
                product.price = item.price;
                product.category = category;
                product.active = item.active == null || item.active;
                product.stock = item.stock == null ? 0 : Math.max(0, item.stock);

                if (isNew) {
                    product.createdAt = Instant.now();
                    product.persist();
                    productsCreated++;
                    if (product.stock > 0) {
                        StockMovement.record(product, product.stock, "INITIAL_SEED", null);
                    }
                } else if (product.stock != previousStock) {
                    int delta = product.stock - previousStock;
                    if (delta != 0) {
                        StockMovement.record(product, delta, "SEED_ADJUST", null);
                    }
                }
            }

            LOG.infof("Product catalog seed completed: categoriesCreated=%d, productsCreated=%d", categoriesCreated, productsCreated);
        } catch (IOException e) {
            LOG.errorf(e, "Unable to seed product catalog from %s", seedFile);
        }
    }

    private String normalized(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static class SeedCatalog {
        public List<SeedCategory> categories;
        public List<SeedProduct> products;
    }

    public static class SeedCategory {
        public String name;
        public String slug;
        public String parentSlug;
        public Boolean active;
    }

    public static class SeedProduct {
        public String name;
        public String slug;
        public String description;
        public BigDecimal price;
        public Integer stock;
        public String categorySlug;
        public Boolean active;
    }
}
