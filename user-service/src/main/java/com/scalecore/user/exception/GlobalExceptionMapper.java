package com.scalecore.user.exception;

import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;

@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Exception> {

    @Override
    public Response toResponse(Exception e) {
        if (e instanceof NotFoundException ex)
            return error(404, ex.getMessage());
        if (e instanceof ForbiddenException)
            return error(403, "Accès interdit");
        if (e instanceof BadRequestException ex)
            return error(400, ex.getMessage());
        if (e instanceof ConstraintViolationException ex) {
            // Agrège toutes les violations de validation en une seule liste
            List<String> violations = ex.getConstraintViolations().stream()
                    .map(v -> v.getPropertyPath() + " : " + v.getMessage())
                    .toList();
            return error(422, "Données invalides", violations);
        }
        return error(500, "Erreur interne");
    }

    private Response error(int status, String message) {
        return error(status, message, null);
    }

    private Response error(int status, String message, List<String> details) {
        var body = new LinkedHashMap<String, Object>();
        body.put("status", status);
        body.put("error", message);
        if (details != null) body.put("details", details);
        body.put("timestamp", Instant.now());
        return Response.status(status).entity(body).build();
    }
}