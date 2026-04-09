package com.scalecore.gateway.filter;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.jwt.JsonWebToken;
import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.ParseException;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class JwtAuthFilter implements ContainerRequestFilter {

    // Routes publiques qui ne nécessitent pas de JWT
    private static final Set<String> PUBLIC_PATHS = Set.of(
        "api/auth/login",
        "api/auth/register",
        "q/health",
        "gateway/auth/token"
    );

    @Inject
    JWTParser jwtParser;

    @Override
    public void filter(ContainerRequestContext ctx) {
        String path = ctx.getUriInfo().getPath();

        // Laisser passer les routes publiques
        if (PUBLIC_PATHS.stream().anyMatch(path::startsWith)) {
            return;
        }

        String authHeader = ctx.getHeaderString(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            abort(ctx, 401, "Token manquant");
            return;
        }

        String token = authHeader.substring(7);

        try {
            JsonWebToken jwt = jwtParser.parse(token);

            // Vérifier expiration
            if (jwt.getExpirationTime() < Instant.now().getEpochSecond()) {
                abort(ctx, 401, "Token expiré");
                return;
            }

            // Injecter les infos user dans les headers pour les services downstream
            ctx.getHeaders().add("X-User-Id", jwt.getSubject());
            ctx.getHeaders().add("X-User-Roles", String.join(",", jwt.getGroups()));

        } catch (ParseException e) {
            abort(ctx, 401, "Token invalide");
        }
    }

    private void abort(ContainerRequestContext ctx, int status, String message) {
        ctx.abortWith(Response.status(status)
            .entity(Map.of("error", message))
            .type(MediaType.APPLICATION_JSON)
            .build());
    }
}