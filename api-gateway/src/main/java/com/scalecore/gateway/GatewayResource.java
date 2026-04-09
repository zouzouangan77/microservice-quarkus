package com.scalecore.gateway;

import com.scalecore.gateway.config.GatewayConfig;

import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Path("/gateway")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class GatewayResource {

    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();

    @Inject
    GatewayConfig gatewayConfig;

    @POST
    @Path("/auth/token")
    @PermitAll
    public Response getToken(String body) {
        return forward("POST", gatewayConfig.services().auth() + "/auth/login", null, body);
    }

    @POST
    @Path("/auth/register")
    @PermitAll
    public Response register(String body) {
        return forward("POST", gatewayConfig.services().auth() + "/auth/register", null, body);
    }

    @GET
    @Path("/users")
    @RolesAllowed({"ADMIN", "USER"})
    public Response users(@HeaderParam("Authorization") String authorizationHeader) {
        return forward("GET", gatewayConfig.services().user() + "/users", authorizationHeader, null);
    }

    @POST
    @Path("/orders")
    @RolesAllowed({"ADMIN", "USER"})
    public Response createOrder(@HeaderParam("Authorization") String authorizationHeader, String body) {
        return forward("POST", gatewayConfig.services().order() + "/orders", authorizationHeader, body);
    }

    @GET
    @Path("/orders")
    @RolesAllowed({"ADMIN", "USER"})
    public Response orders(@HeaderParam("Authorization") String authorizationHeader) {
        return forward("GET", gatewayConfig.services().order() + "/orders", authorizationHeader, null);
    }

    @GET
    @Path("/products")
    @RolesAllowed({"ADMIN", "USER"})
    public Response products(@HeaderParam("Authorization") String authorizationHeader) {
        return forward("GET", gatewayConfig.services().product() + "/products", authorizationHeader, null);
    }

    private Response forward(String method, String url, String authorizationHeader, String body) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json");

            if (authorizationHeader != null && !authorizationHeader.isBlank()) {
                builder.header("Authorization", authorizationHeader);
            }

            if ("POST".equals(method)) {
                builder.POST(HttpRequest.BodyPublishers.ofString(body == null ? "" : body));
            } else {
                builder.GET();
            }

            HttpResponse<String> response = HTTP_CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return Response.status(response.statusCode()).entity(response.body()).build();
        } catch (IOException | InterruptedException ex) {
            Thread.currentThread().interrupt();
            return Response.status(Response.Status.BAD_GATEWAY)
                    .entity("Gateway forwarding failed: " + ex.getMessage())
                    .build();
        }
    }
}
