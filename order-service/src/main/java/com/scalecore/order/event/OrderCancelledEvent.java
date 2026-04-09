package com.scalecore.order.event;

import com.scalecore.order.entity.Order;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// OrderCancelledEvent.java — publié sur order.cancelled
public record OrderCancelledEvent(
    UUID      orderId,
    UUID      userId,
    Instant   cancelledAt,
    List<ItemDetail> items  // pour que Product Service restaure le stock
) {
    public record ItemDetail(UUID productId, int quantity) {}

    public static OrderCancelledEvent from(Order order) {
        var items = order.items.stream()
            .map(i -> new OrderCancelledEvent.ItemDetail(i.productId, i.quantity))
            .toList();
        return new OrderCancelledEvent(
            order.id, order.userId, Instant.now(), items
        );
    }
}
