package com.scalecore.order.event;

import com.scalecore.order.entity.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderCreatedEvent(
    UUID      orderId,
    UUID      userId,
    Instant   createdAt,
    List<ItemDetail> items,
    BigDecimal totalAmount
) {
    public record ItemDetail(UUID productId, int quantity, BigDecimal unitPrice) {}

    // Factory depuis l'entité
    public static OrderCreatedEvent from(Order order) {
        var items = order.items.stream()
            .map(i -> new ItemDetail(i.productId, i.quantity, i.unitPrice))
            .toList();
        return new OrderCreatedEvent(
            order.id, order.userId, order.createdAt, items, order.totalAmount
        );
    }
}
