package com.scalecore.order.service;

import com.scalecore.order.entity.Order;
import com.scalecore.order.entity.OrderItem;
import com.scalecore.order.event.OrderCancelledEvent;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class OrderServiceTest {

    @Test
    void shouldCalculateTotalFromItems() {
        OrderService service = new OrderService();

        OrderItem item1 = new OrderItem();
        item1.quantity = 2;
        item1.unitPrice = new BigDecimal("19.90");

        OrderItem item2 = new OrderItem();
        item2.quantity = 1;
        item2.unitPrice = new BigDecimal("10.00");

        BigDecimal total = service.calculateTotal(List.of(item1, item2));

        assertEquals(0, new BigDecimal("49.80").compareTo(total));
    }

    @Test
    void shouldApplyValidTransition() {
        OrderService service = new OrderService();
        service.orderCancelledEmitter = mock(Emitter.class);

        Order order = new Order();
        order.status = Order.OrderStatus.PENDING;

        service.applyTransition(order, Order.OrderStatus.CONFIRMED);

        assertEquals(Order.OrderStatus.CONFIRMED, order.status);
    }

    @Test
    void shouldRejectInvalidTransition() {
        OrderService service = new OrderService();
        service.orderCancelledEmitter = mock(Emitter.class);

        Order order = new Order();
        order.status = Order.OrderStatus.PENDING;

        assertThrows(IllegalStateException.class,
            () -> service.applyTransition(order, Order.OrderStatus.DELIVERED));
    }

    @Test
    void shouldPublishCancelledEventWhenTransitioningToCancelled() {
        OrderService service = new OrderService();
        service.orderCancelledEmitter = mock(Emitter.class);

        OrderItem item = new OrderItem();
        item.productId = UUID.randomUUID();
        item.quantity = 1;
        item.unitPrice = new BigDecimal("25.00");

        Order order = new Order();
        order.id = UUID.randomUUID();
        order.userId = UUID.randomUUID();
        order.status = Order.OrderStatus.PENDING;
        order.items = List.of(item);

        service.applyTransition(order, Order.OrderStatus.CANCELLED);

        verify(service.orderCancelledEmitter, times(1)).send(org.mockito.ArgumentMatchers.any(OrderCancelledEvent.class));
        assertEquals(Order.OrderStatus.CANCELLED, order.status);
    }
}
