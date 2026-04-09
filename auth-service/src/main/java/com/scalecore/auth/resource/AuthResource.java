package com.scalecore.auth.resource;

import com.scalecore.auth.dto.LoginRequest;
import com.scalecore.auth.dto.RegisterRequest;
import com.scalecore.auth.dto.TokenResponse;
import com.scalecore.auth.entity.User;
import com.scalecore.auth.service.AuthService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

import java.util.Map;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    AuthService authService;

    @POST
    @Path("/register")
    @Transactional
    public Response register(@Valid RegisterRequest req) {
        User user = authService.register(req);
        return Response.status(201)
                .entity(Map.of(
                        "message", "Compte cree avec succes",
                        "userId", user.id
                ))
                .build();
    }

    @POST
    @Path("/login")
    public TokenResponse login(@Valid LoginRequest req) {
        return authService.login(req);
    }

    @GET
    @Path("/me")
    @RolesAllowed({"USER", "ADMIN"})
    public Response me(@Context SecurityContext ctx) {
        return Response.ok(Map.of(
                "subject", ctx.getUserPrincipal().getName(),
                "roles", ctx.isUserInRole("ADMIN") ? "ADMIN" : "USER"
        )).build();
    }
}