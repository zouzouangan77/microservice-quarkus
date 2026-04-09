package com.scalecore.product.event;

import io.quarkus.kafka.client.serialization.ObjectMapperDeserializer;

public class OrderCancelledEventDeserializer extends ObjectMapperDeserializer<OrderCancelledEvent> {

    public OrderCancelledEventDeserializer() {
        super(OrderCancelledEvent.class);
    }
}
