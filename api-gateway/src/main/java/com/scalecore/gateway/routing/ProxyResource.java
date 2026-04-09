package com.scalecore.gateway.routing;

import com.scalecore.gateway.config.GatewayConfig;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Path("/api")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ProxyResource {

    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();

    @Inject
    GatewayConfig gatewayConfig;

    @GET
    @Path("/users/{path: .*}")
    public Response proxyUsers(
            @PathParam("path") String path,
            @HeaderParam("X-User-Id") String userId,
            @HeaderParam("X-User-Roles") String roles) {
        return forward("GET", gatewayConfig.services().user() + "/users/" + path, userId, roles, null);
    }

    @GET
    @Path("/orders/{path: .*}")
    public Response proxyOrdersGet(
            @PathParam("path") String path,
            @HeaderParam("X-User-Id") String userId,
            @HeaderParam("X-User-Roles") String roles) {
        return forward("GET", gatewayConfig.services().order() + "/orders/" + path, userId, roles, null);
    }

    @POST
    @Path("/orders/{path: .*}")
    public Response proxyOrdersPost(
            @PathParam("path") String path,
            @HeaderParam("X-User-Id") String userId,
            @HeaderParam("X-User-Roles") String roles,
            String body) {
        return forward("POST", gatewayConfig.services().order() + "/orders/" + path, userId, roles, body);
    }

    @PUT
    @Path("/orders/{path: .*}")
    public Response proxyOrdersPut(
            @PathParam("path") String path,
            @HeaderParam("X-User-Id") String userId,
            @HeaderParam("X-User-Roles") String roles,
            String body) {
        return forward("PUT", gatewayConfig.services().order() + "/orders/" + path, userId, roles, body);
    }

    @DELETE
    @Path("/orders/{path: .*}")
    public Response proxyOrdersDelete(
            @PathParam("path") String path,
            @HeaderParam("X-User-Id") String userId,
            @HeaderParam("X-User-Roles") String roles) {
        return forward("DELETE", gatewayConfig.services().order() + "/orders/" + path, userId, roles, null);
    }

    @GET
    @Path("/products/{path: .*}")
    public Response proxyProducts(@PathParam("path") String path) {
        return forward("GET", gatewayConfig.services().product() + "/products/" + path, null, null, null);
    }

    private Response forward(String method, String url, String userId, String roles, String body) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json");

            if (userId != null && !userId.isBlank()) {
                builder.header("X-User-Id", userId);
            }
            if (roles != null && !roles.isBlank()) {
                builder.header("X-User-Roles", roles);
            }

            switch (method) {
                case "POST" -> builder.POST(HttpRequest.BodyPublishers.ofString(body == null ? "" : body));
                case "PUT" -> builder.PUT(HttpRequest.BodyPublishers.ofString(body == null ? "" : body));
                case "DELETE" -> builder.DELETE();
                default -> builder.GET();
            }

            HttpResponse<String> response = HTTP_CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return Response.status(response.statusCode()).entity(response.body()).build();
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            return Response.status(Response.Status.BAD_GATEWAY)
                    .entity("Proxy forwarding failed: " + e.getMessage())
                    .build();
        }
    }
}