package com.scalecore.product.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;



// StockMovement.java — audit trail des mouvements de stock
@Entity
@Table(name = "stock_movements")
public class StockMovement extends PanacheEntityBase {

    @Id @GeneratedValue
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    public Product product;

    public int delta;             // positif = entrée, négatif = sortie
    public String reason;         // "ORDER_CREATED", "ORDER_CANCELLED", "ADMIN_ADJUSTMENT"
    public UUID orderId;          // nullable — rempli si déclenché par une commande
    public Instant createdAt = Instant.now();

    public static StockMovement record(Product p, int delta, String reason, UUID orderId) {
        var m = new StockMovement();
        m.product = p; m.delta = delta; m.reason = reason; m.orderId = orderId;
        m.persist();
        return m;
    }
}