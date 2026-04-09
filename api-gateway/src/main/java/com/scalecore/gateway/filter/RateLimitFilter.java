package com.scalecore.gateway.filter;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Provider
@Priority(Priorities.USER)
public class RateLimitFilter implements ContainerRequestFilter {

    // Fenêtre glissante par IP : max 100 req/min
    private final ConcurrentHashMap<String, Deque<Long>> requestLog = new ConcurrentHashMap<>();
    private static final int MAX_REQUESTS = 100;
    private static final long WINDOW_MS = 60_000;

    @Override
    public void filter(ContainerRequestContext ctx) {
        String clientIp = ctx.getHeaderString("X-Forwarded-For");
        if (clientIp == null) clientIp = "unknown";

        long now = System.currentTimeMillis();
        requestLog.compute(clientIp, (ip, timestamps) -> {
            if (timestamps == null) timestamps = new ArrayDeque<>();
            // Purger les entrées hors fenêtre
            timestamps.removeIf(t -> now - t > WINDOW_MS);
            timestamps.addLast(now);
            return timestamps;
        });

        int count = requestLog.get(clientIp).size();
        if (count > MAX_REQUESTS) {
            ctx.abortWith(Response.status(429)
                .header("Retry-After", "60")
                .entity(Map.of(
                    "error", "Rate limit dépassé",
                    "limit", MAX_REQUESTS,
                    "window", "60s"
                ))
                .type(MediaType.APPLICATION_JSON)
                .build());
        }
    }
}