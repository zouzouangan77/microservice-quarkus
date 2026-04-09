package com.scalecore.order.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_items")
public class OrderItem extends PanacheEntityBase {

    @Id @GeneratedValue
    public UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    public Order order;

    @Column(nullable = false)
    public UUID productId;

    @Column(nullable = false)
    public String productName;   // snapshot au moment de la commande

    @Column(nullable = false)
    public int quantity;

    @Column(nullable = false, precision = 10, scale = 2)
    public BigDecimal unitPrice; // snapshot du prix à l'achat
}