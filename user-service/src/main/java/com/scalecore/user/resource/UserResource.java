package com.scalecore.user.resource;

import com.scalecore.user.dto.PagedResponse;
import com.scalecore.user.dto.UpdateUserRequest;
import com.scalecore.user.dto.UserResponse;
import com.scalecore.user.service.UserService;
import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.annotation.security.RolesAllowed;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.util.UUID;

@Path("/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Authenticated  // tout le service requiert un JWT valide
public class UserResource {

    @Inject
    UserService userService;

    @Inject
    JsonWebToken jwt; // token injecté automatiquement par Quarkus

    // ---- GET /users?page=0&size=20 ---- (ADMIN seulement)
    @GET
    @RolesAllowed("ADMIN")
    public PagedResponse<UserResponse> listUsers(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("20") int size) {
        return userService.listUsers(page, size);
    }

    // ---- GET /users/{id} ---- (soi-même ou ADMIN)
    @GET
    @Path("/{id}")
    @RolesAllowed({"USER", "ADMIN", "MODERATOR"})
    public UserResponse getUser(@PathParam("id") UUID id) {
        UUID requesterId = UUID.fromString(jwt.getSubject());
        String role = jwt.getGroups().stream().findFirst().orElse("USER");

        // Un USER normal ne peut voir que son propre profil
        if (!id.equals(requesterId) && !"ADMIN".equals(role)) {
            throw new ForbiddenException("Accès refusé");
        }
        return userService.getById(id);
    }

    // ---- PUT /users/{id} ---- (soi-même ou ADMIN)
    @PUT
    @Path("/{id}")
    @RolesAllowed({"USER", "ADMIN"})
    @Transactional
    public UserResponse updateUser(
            @PathParam("id") UUID id,
            @Valid UpdateUserRequest req) {

        UUID requesterId = UUID.fromString(jwt.getSubject());
        String requesterRole = jwt.getGroups().iterator().next();

        return userService.updateUser(id, requesterId, requesterRole, req);
    }

    // ---- DELETE /users/{id} ---- (ADMIN seulement, soft delete)
    @DELETE
    @Path("/{id}")
    @RolesAllowed("ADMIN")
    @Transactional
    public Response deactivateUser(@PathParam("id") UUID id) {
        UUID requesterId = UUID.fromString(jwt.getSubject());
        userService.deactivateUser(id, requesterId, "ADMIN");
        return Response.noContent().build(); // 204
    }

    // ---- GET /users/me ---- raccourci pratique
    @GET
    @Path("/me")
    @RolesAllowed({"USER", "ADMIN", "MODERATOR"})
    public UserResponse getMe() {
        UUID myId = UUID.fromString(jwt.getSubject());
        return userService.getById(myId);
    }
}