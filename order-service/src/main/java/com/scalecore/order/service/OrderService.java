package com.scalecore.order.service;

import com.scalecore.order.dto.OrderRequest;
import com.scalecore.order.dto.OrderResponse;
import com.scalecore.order.entity.Order;
import com.scalecore.order.entity.OrderItem;
import com.scalecore.order.event.OrderCancelledEvent;
import com.scalecore.order.event.OrderCreatedEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.jboss.logging.Logger;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class OrderService {

    private static final Logger Log = Logger.getLogger(OrderService.class);

    // Emitters — canaux de publication vers Kafka
    // Le nom correspond au channel configuré dans application.properties
    @Channel("order-created-out")
    Emitter<OrderCreatedEvent> orderCreatedEmitter;

    @Channel("order-cancelled-out")
    Emitter<OrderCancelledEvent> orderCancelledEmitter;

    @Transactional
    public OrderResponse createOrder(UUID userId, OrderRequest req) {
        // 1. Construire l'entité
        Order order = new Order();
        order.userId = userId;

        order.items = req.items().stream().map(item -> {
            OrderItem oi = new OrderItem();
            oi.order       = order;
            oi.productId   = item.productId();
            oi.productName = item.productName();
            oi.quantity    = item.quantity();
            oi.unitPrice   = item.unitPrice();
            return oi;
        }).toList();

        order.totalAmount = calculateTotal(order.items);

        // 2. Persister EN PREMIER — si Kafka échoue, on peut rejouer
        order.persist();

        // 3. Publier APRÈS le persist (mais dans la même méthode @Transactional)
        //    Quarkus publie effectivement après le commit de la transaction
        OrderCreatedEvent event = OrderCreatedEvent.from(order);
        orderCreatedEmitter.send(event)
            .whenComplete((result, ex) -> {
                if (ex != null) {
                    Log.errorf("Échec publication Kafka pour order %s : %s",
                        order.id, ex.getMessage());
                    // En production : stocker dans une outbox table plutôt que logger
                }
            });

        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse updateStatus(UUID orderId, UUID requesterId,
                                      String role, Order.OrderStatus newStatus) {
        Order order = findOrderSecure(orderId, requesterId, role);

        applyTransition(order, newStatus);

        return OrderResponse.from(order);
    }

    BigDecimal calculateTotal(List<OrderItem> items) {
        return items.stream()
            .map(i -> i.unitPrice.multiply(BigDecimal.valueOf(i.quantity)))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    void applyTransition(Order order, Order.OrderStatus newStatus) {
        // Valide la transition via la machine à états de l'entité
        order.transitionTo(newStatus);

        // Si annulation → publier l'event de restauration du stock
        if (newStatus == Order.OrderStatus.CANCELLED) {
            orderCancelledEmitter.send(OrderCancelledEvent.from(order));
        }
    }

    @Transactional
    public List<OrderResponse> getUserOrders(UUID userId) {
        return Order.findByUserId(userId).stream()
            .map(OrderResponse::from)
            .toList();
    }

    @Transactional
    public OrderResponse getOrder(UUID orderId, UUID requesterId, String role) {
        return OrderResponse.from(findOrderSecure(orderId, requesterId, role));
    }

    // Finder sécurisé : un USER ne voit que ses propres commandes
    private Order findOrderSecure(UUID orderId, UUID requesterId, String role) {
        Order order = Order.<Order>findByIdOptional(orderId)
            .orElseThrow(() -> new NotFoundException("Commande introuvable"));

        boolean isAdmin = "ADMIN".equals(role);
        boolean isOwner = order.userId.equals(requesterId);

        if (!isAdmin && !isOwner) {
            throw new ForbiddenException("Accès refusé");
        }
        return order;
    }
}