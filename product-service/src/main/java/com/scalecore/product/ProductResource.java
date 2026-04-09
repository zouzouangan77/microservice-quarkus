package com.scalecore.product;

import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/products")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ProductResource {

    @GET
    @RolesAllowed({"admin", "user"})
    public List<ProductEntity> all() {
        return ProductEntity.listAll();
    }

    @POST
    @Transactional
    @RolesAllowed("admin")
    public Response create(CreateProductRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("name is required")
                    .build();
        }

        ProductEntity product = new ProductEntity();
        product.name = request.name();
        product.stock = request.stock() == null ? 0 : request.stock();
        product.persist();

        return Response.status(Response.Status.CREATED).entity(product).build();
    }
}
