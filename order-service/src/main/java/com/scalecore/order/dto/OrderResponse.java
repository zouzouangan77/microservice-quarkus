package com.scalecore.order.dto;

import com.scalecore.order.entity.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
    UUID id,
    UUID userId,
    String status,
    List<Item> items,
    BigDecimal totalAmount,
    Instant createdAt,
    Instant updatedAt
) {
    public record Item(
        UUID productId,
        String productName,
        int quantity,
        BigDecimal unitPrice
    ) {
    }


    public static OrderResponse from(Order order) {
        List<Item> responseItems = order.items.stream()
            .map(i -> new Item(i.productId, i.productName, i.quantity, i.unitPrice))
            .toList();

        return new OrderResponse(
            order.id,
            order.userId,
            order.status.name(),
            responseItems,
            order.totalAmount,
            order.createdAt,
            order.updatedAt
        );
    }
}