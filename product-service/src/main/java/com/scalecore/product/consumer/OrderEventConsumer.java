package com.scalecore.product.consumer;

import com.scalecore.product.event.OrderCancelledEvent;
import com.scalecore.product.event.OrderCreatedEvent;
import com.scalecore.product.service.StockService;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.eclipse.microprofile.reactive.messaging.Message;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

@ApplicationScoped
public class OrderEventConsumer {

    private static final Logger Log = Logger.getLogger(OrderEventConsumer.class);

    @Inject
    StockService stockService;

    @Incoming("order-created-in")
    @Transactional
    public CompletionStage<Void> onOrderCreated(Message<OrderCreatedEvent> msg) {
        OrderCreatedEvent event = msg.getPayload();
        Log.infof("Event reçu : order.created %s — %d produit(s)",
            event.orderId(), event.items().size());

        try {
            var items = event.items().stream()
                .map(i -> new StockService.StockItem(i.productId(), i.quantity()))
                .toList();

            List<UUID> outOfStock = stockService.decrementStock(event.orderId(), items);

            if (!outOfStock.isEmpty()) {
                // En production : publier un event "stock.insufficient"
                // pour déclencher une saga de compensation côté Order Service
                Log.errorf("Rupture stock pour commande %s — produits : %s",
                    event.orderId(), outOfStock);
            }

            return msg.ack(); // acknowledge = offset commité dans Kafka

        } catch (Exception e) {
            Log.errorf("Erreur traitement order.created %s : %s",
                event.orderId(), e.getMessage());
            return msg.nack(e); // nack = message remis en file (retry)
        }
    }

    @Incoming("order-cancelled-in")
    @Transactional
    public CompletionStage<Void> onOrderCancelled(Message<OrderCancelledEvent> msg) {
        OrderCancelledEvent event = msg.getPayload();
        Log.infof("Event reçu : order.cancelled %s", event.orderId());

        try {
            var items = event.items().stream()
                .map(i -> new StockService.StockItem(i.productId(), i.quantity()))
                .toList();

            stockService.restoreStock(event.orderId(), items);
            return msg.ack();

        } catch (Exception e) {
            Log.errorf("Erreur restauration stock commande %s : %s",
                event.orderId(), e.getMessage());
            return msg.nack(e);
        }
    }
}