package com.scalecore.order.dto;

import com.scalecore.order.entity.Order;
import com.scalecore.order.entity.OrderItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderResponseTest {

    @Test
    void shouldMapOrderToResponse() {
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        OrderItem item = new OrderItem();
        item.productId = UUID.randomUUID();
        item.productName = "Clavier";
        item.quantity = 2;
        item.unitPrice = new BigDecimal("49.90");

        Order order = new Order();
        order.id = orderId;
        order.userId = userId;
        order.status = Order.OrderStatus.PENDING;
        order.items = List.of(item);
        order.totalAmount = new BigDecimal("99.80");
        order.createdAt = Instant.parse("2026-04-09T10:00:00Z");
        order.updatedAt = Instant.parse("2026-04-09T10:05:00Z");

        OrderResponse response = OrderResponse.from(order);

        assertEquals(orderId, response.id());
        assertEquals(userId, response.userId());
        assertEquals("PENDING", response.status());
        assertEquals(1, response.items().size());
        assertEquals(item.productId, response.items().get(0).productId());
        assertEquals(item.productName, response.items().get(0).productName());
        assertEquals(item.quantity, response.items().get(0).quantity());
        assertEquals(0, item.unitPrice.compareTo(response.items().get(0).unitPrice()));
        assertEquals(0, order.totalAmount.compareTo(response.totalAmount()));
        assertEquals(order.createdAt, response.createdAt());
        assertEquals(order.updatedAt, response.updatedAt());
    }
}
