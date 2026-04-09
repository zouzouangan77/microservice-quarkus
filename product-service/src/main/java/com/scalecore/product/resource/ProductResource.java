package com.scalecore.product.resource;

import com.scalecore.product.dto.CategoryResponse;
import com.scalecore.product.dto.PagedResponse;
import com.scalecore.product.dto.ProductRequest;
import com.scalecore.product.dto.ProductResponse;
import com.scalecore.product.dto.ProductSearchParams;
import com.scalecore.product.service.ProductService;
import com.scalecore.product.service.StockService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.BeanParam;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Path("/products")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProductResource {

    @Inject ProductService productService;
    @Inject StockService   stockService;

    // ---- Endpoints publics — pas de @Authenticated ----

    @GET
    public PagedResponse<ProductResponse> search(@BeanParam ProductSearchParams params) {
        return productService.search(params);
    }

    @GET
    @Path("/{slug}")
    public ProductResponse getBySlug(@PathParam("slug") String slug) {
        return productService.getBySlug(slug);
    }

    @GET
    @Path("/categories")
    public List<CategoryResponse> categories() {
        return productService.getCategories();
    }

    // ---- Endpoints admin ----

    @POST
    @RolesAllowed("ADMIN")
    @Transactional
    public Response create(@Valid ProductRequest req) {
        return Response.status(201).entity(productService.create(req)).build();
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("ADMIN")
    @Transactional
    public ProductResponse update(@PathParam("id") UUID id, @Valid ProductRequest req) {
        return productService.update(id, req);
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed("ADMIN")
    public Response delete(@PathParam("id") UUID id) {
        productService.delete(id);
        return Response.noContent().build();
    }

    @POST
    @Path("/{id}/stock")
    @RolesAllowed("ADMIN")
    @Transactional
    public Response adjustStock(
            @PathParam("id") UUID id,
            @QueryParam("delta") int delta,
            @QueryParam("reason") String reason) {
        stockService.adjustStock(id, delta, reason);
        return Response.ok(Map.of("message", "Stock ajusté", "delta", delta)).build();
    }
}