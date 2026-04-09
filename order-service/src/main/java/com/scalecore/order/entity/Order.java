package com.scalecore.order.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order extends PanacheEntityBase {

    @Id @GeneratedValue
    public UUID id;

    @Column(nullable = false)
    public UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public OrderStatus status = OrderStatus.PENDING;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    public List<OrderItem> items = new ArrayList<>();

    @Column(nullable = false, precision = 10, scale = 2)
    public BigDecimal totalAmount;

    @Column(updatable = false)
    public Instant createdAt = Instant.now();

    public Instant updatedAt = Instant.now();

    // Transitions autorisées — toute autre levée une exception
    public void transitionTo(OrderStatus next) {
        if (!status.canTransitionTo(next)) {
            throw new IllegalStateException(
                "Transition interdite : %s → %s".formatted(status, next)
            );
        }
        this.status = next;
        this.updatedAt = Instant.now();
    }

    public static List<Order> findByUserId(UUID userId) {
        return list("userId = ?1 ORDER BY createdAt DESC", userId);
    }

    public enum OrderStatus {
        PENDING, CONFIRMED, SHIPPED, DELIVERED, CANCELLED;

        public boolean canTransitionTo(OrderStatus next) {
            return switch (this) {
                case PENDING    -> next == CONFIRMED || next == CANCELLED;
                case CONFIRMED  -> next == SHIPPED   || next == CANCELLED;
                case SHIPPED    -> next == DELIVERED;
                default         -> false; // DELIVERED et CANCELLED sont terminaux
            };
        }
    }
}
