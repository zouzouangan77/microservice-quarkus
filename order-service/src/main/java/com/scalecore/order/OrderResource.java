package com.scalecore.order;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;

import java.util.List;

@Path("/orders")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class OrderResource {

    @Inject
    @Channel("order-created")
    Emitter<String> orderCreatedEmitter;

    @GET
    @RolesAllowed({"admin", "user"})
    public List<OrderEntity> all() {
        return OrderEntity.listAll();
    }

    @POST
    @Transactional
    @RolesAllowed("user")
    public Response create(CreateOrderRequest request) {
        if (request == null || request.productId() == null || request.quantity() == null || request.quantity() <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("productId and positive quantity are required")
                    .build();
        }

        OrderEntity order = new OrderEntity();
        order.productId = request.productId();
        order.quantity = request.quantity();
        order.status = "CREATED";
        order.persist();

        orderCreatedEmitter.send(order.productId + "," + order.quantity);
        return Response.status(Response.Status.CREATED).entity(order).build();
    }
}
