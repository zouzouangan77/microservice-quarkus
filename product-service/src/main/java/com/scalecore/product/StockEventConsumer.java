package com.scalecore.product;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.reactive.messaging.Incoming;

@ApplicationScoped
public class StockEventConsumer {

    @Incoming("order-created-in")
    @Transactional
    public void onOrderCreated(String payload) {
        if (payload == null || payload.isBlank()) {
            return;
        }

        String[] parts = payload.split(",");
        if (parts.length != 2) {
            return;
        }

        Long productId;
        Integer quantity;

        try {
            productId = Long.parseLong(parts[0]);
            quantity = Integer.parseInt(parts[1]);
        } catch (NumberFormatException ex) {
            return;
        }

        ProductEntity product = ProductEntity.findById(productId);
        if (product == null || product.stock == null) {
            return;
        }

        product.stock = Math.max(0, product.stock - quantity);
    }
}
