package com.dnyanesh_khandekar.Rate_Limiter_server.Filter;

import com.dnyanesh_khandekar.Rate_Limiter_server.DTO.RateLimitResult;
import com.dnyanesh_khandekar.Rate_Limiter_server.Service.RateLimiterService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private final RateLimiterService rateLimiterService;

    public RateLimitFilter(RateLimiterService rateLimiterService) {
        this.rateLimiterService = rateLimiterService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String clientId = request.getHeader("X-API-Key");

        if (clientId == null || clientId.isBlank()) {
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            response.setContentType("text/plain");
            response.getWriter().write("Missing X-API-Key header");
            return;
        }

        RateLimitResult result;
        try {
            result = rateLimiterService.checkRateLimit(clientId);
        } catch (Exception e) {
            // Defensive: anything unexpected that slips past the circuit breaker
            // should never leak a stack trace to the client.
            log.error("Unexpected error checking rate limit for client {}", clientId, e);
            response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            response.setContentType("text/plain");
            response.getWriter().write("Internal error");
            return;
        }

        if (!result.allowed()) {
            long retryAfterSeconds = Math.max(
                    1,
                    (long) Math.ceil(result.retryAfterMillis() / 1000.0)
            );

            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("text/plain");
            // Retry-After per RFC 9110 — must be the STANDARD header name,
            // not a custom "X-" prefixed one, or clients/proxies won't honor it.
            response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
            response.getWriter().write("Too many requests");
            return;
        }

        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remainingTokens()));
        filterChain.doFilter(request, response);
    }
}