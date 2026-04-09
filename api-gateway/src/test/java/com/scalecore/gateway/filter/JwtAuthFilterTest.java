package com.scalecore.gateway.filter;

import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.ParseException;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtAuthFilterTest {

    @Test
    void shouldBypassPublicPathWithoutToken() {
        JwtAuthFilter filter = new JwtAuthFilter();
        JWTParser parser = mock(JWTParser.class);
        filter.jwtParser = parser;

        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        UriInfo uriInfo = mock(UriInfo.class);
        when(ctx.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("gateway/auth/token");

        filter.filter(ctx);

        verify(ctx, never()).abortWith(any(Response.class));
    }

    @Test
    void shouldAbortWhenAuthorizationHeaderMissing() {
        JwtAuthFilter filter = new JwtAuthFilter();
        filter.jwtParser = mock(JWTParser.class);

        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        UriInfo uriInfo = mock(UriInfo.class);
        when(ctx.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("gateway/products");
        when(ctx.getHeaderString(HttpHeaders.AUTHORIZATION)).thenReturn(null);

        filter.filter(ctx);

        ArgumentCaptor<Response> responseCaptor = ArgumentCaptor.forClass(Response.class);
        verify(ctx).abortWith(responseCaptor.capture());
        Response response = responseCaptor.getValue();
        assertEquals(401, response.getStatus());
        assertTrue(response.hasEntity());
    }

    @Test
    void shouldAddUserHeadersWhenTokenValid() throws ParseException {
        JwtAuthFilter filter = new JwtAuthFilter();
        JWTParser parser = mock(JWTParser.class);
        filter.jwtParser = parser;

        JsonWebToken jwt = mock(JsonWebToken.class);
        when(jwt.getExpirationTime()).thenReturn(Instant.now().plusSeconds(300).getEpochSecond());
        when(jwt.getSubject()).thenReturn("user-123");
        when(jwt.getGroups()).thenReturn(Set.of("USER", "ADMIN"));
        when(parser.parse("valid-token")).thenReturn(jwt);

        MultivaluedHashMap<String, String> headers = new MultivaluedHashMap<>();

        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        UriInfo uriInfo = mock(UriInfo.class);
        when(ctx.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("gateway/products");
        when(ctx.getHeaderString(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer valid-token");
        when(ctx.getHeaders()).thenReturn(headers);

        filter.filter(ctx);

        verify(ctx, never()).abortWith(any(Response.class));
        assertEquals("user-123", headers.getFirst("X-User-Id"));
        assertTrue(headers.getFirst("X-User-Roles").contains("USER"));
        assertTrue(headers.getFirst("X-User-Roles").contains("ADMIN"));
    }

    @Test
    void shouldAbortWhenTokenCannotBeParsed() throws ParseException {
        JwtAuthFilter filter = new JwtAuthFilter();
        JWTParser parser = mock(JWTParser.class);
        filter.jwtParser = parser;

        when(parser.parse("bad-token")).thenThrow(new ParseException("invalid"));

        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        UriInfo uriInfo = mock(UriInfo.class);
        when(ctx.getUriInfo()).thenReturn(uriInfo);
        when(uriInfo.getPath()).thenReturn("gateway/orders");
        when(ctx.getHeaderString(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer bad-token");

        filter.filter(ctx);

        ArgumentCaptor<Response> responseCaptor = ArgumentCaptor.forClass(Response.class);
        verify(ctx).abortWith(responseCaptor.capture());
        assertEquals(401, responseCaptor.getValue().getStatus());
    }
}
