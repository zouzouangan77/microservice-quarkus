package com.scalecore.order.resource;

import com.scalecore.order.dto.OrderRequest;
import com.scalecore.order.dto.OrderResponse;
import com.scalecore.order.entity.Order;
import com.scalecore.order.service.OrderService;
import io.quarkus.security.Authenticated;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Path("/orders")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated
public class OrderResource {

    @Inject OrderService orderService;
    @Inject JsonWebToken  jwt;

    @POST
    @RolesAllowed({"USER", "ADMIN"})
    @Transactional
    public Response createOrder(@Valid OrderRequest req) {
        UUID userId = requesterId();
        OrderResponse order = orderService.createOrder(userId, req);
        return Response.status(201).entity(order).build();
    }

    @GET
    @RolesAllowed({"USER", "ADMIN"})
    public List<OrderResponse> myOrders() {
        return orderService.getUserOrders(requesterId());
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({"USER", "ADMIN"})
    public OrderResponse getOrder(@PathParam("id") UUID id) {
        UUID   me   = requesterId();
        String role = jwt.getGroups().iterator().next();
        return orderService.getOrder(id, me, role);
    }

    @PUT
    @Path("/{id}/status")
    @RolesAllowed({"USER", "ADMIN"})
    public OrderResponse updateStatus(
            @PathParam("id") UUID id,
            @QueryParam("status") Order.OrderStatus newStatus) {
        UUID   me   = requesterId();
        String role = jwt.getGroups().iterator().next();
        return orderService.updateStatus(id, me, role, newStatus);
    }

    private UUID requesterId() {
        String subject = jwt.getSubject();
        try {
            return UUID.fromString(subject);
        } catch (IllegalArgumentException ex) {
            // Compatibility fallback for numeric/non-UUID subjects emitted by auth-service.
            return UUID.nameUUIDFromBytes(("auth-sub:" + subject).getBytes(StandardCharsets.UTF_8));
        }
    }
}