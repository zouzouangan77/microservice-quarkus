package com.scalecore.gateway.filter;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateLimitFilterTest {

    @Test
    void shouldAllowRequestUnderLimit() {
        RateLimitFilter filter = new RateLimitFilter();

        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        when(ctx.getHeaderString("X-Forwarded-For")).thenReturn("10.0.0.1");

        filter.filter(ctx);

        verify(ctx, never()).abortWith(any(Response.class));
    }

    @Test
    void shouldAbortRequestWhenLimitExceeded() {
        RateLimitFilter filter = new RateLimitFilter();

        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        when(ctx.getHeaderString("X-Forwarded-For")).thenReturn("10.0.0.2");

        for (int i = 0; i < 101; i++) {
            filter.filter(ctx);
        }

        ArgumentCaptor<Response> responseCaptor = ArgumentCaptor.forClass(Response.class);
        verify(ctx).abortWith(responseCaptor.capture());
        assertEquals(429, responseCaptor.getValue().getStatus());
    }
}
