package com.scalecore.order;

public record CreateOrderRequest(Long productId, Integer quantity) {
}
