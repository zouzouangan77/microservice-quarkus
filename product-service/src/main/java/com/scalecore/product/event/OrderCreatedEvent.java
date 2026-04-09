package com.scalecore.product.event;

import java.util.List;
import java.util.UUID;

public record OrderCreatedEvent(UUID orderId, List<OrderItem> items) {

    public record OrderItem(UUID productId, int quantity) {
    }
}
