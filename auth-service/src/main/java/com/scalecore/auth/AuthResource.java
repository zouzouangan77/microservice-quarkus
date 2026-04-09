package com.scalecore.auth;

import io.smallrye.jwt.build.Jwt;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.Instant;
import java.util.Set;

@Path("/auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    @POST
    @Path("/token")
    public Response token(LoginRequest request) {
        if (request == null || request.username() == null || request.username().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("username is required")
                    .build();
        }

        String role = (request.role() == null || request.role().isBlank()) ? "user" : request.role();

        String jwt = Jwt.issuer("auth-service")
                .upn(request.username())
                .groups(Set.of(role))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .sign();

        return Response.ok(new TokenResponse(jwt, 3600)).build();
    }

    public record TokenResponse(String accessToken, long expiresInSeconds) {
    }
}
