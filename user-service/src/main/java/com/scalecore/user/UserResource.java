package com.scalecore.user;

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

@Path("/users")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class UserResource {

    @GET
    @RolesAllowed({"admin", "user"})
    public List<UserEntity> all() {
        return UserEntity.listAll();
    }

    @POST
    @Transactional
    @RolesAllowed("admin")
    public Response create(CreateUserRequest request) {
        if (request == null || request.username() == null || request.username().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("username is required")
                    .build();
        }

        UserEntity user = new UserEntity();
        user.username = request.username();
        user.email = request.email();
        user.persist();

        return Response.status(Response.Status.CREATED).entity(user).build();
    }
}
