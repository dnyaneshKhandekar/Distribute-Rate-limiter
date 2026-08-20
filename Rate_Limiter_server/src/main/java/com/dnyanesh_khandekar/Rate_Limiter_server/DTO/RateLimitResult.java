package com.dnyanesh_khandekar.Rate_Limiter_server.DTO;

public record RateLimitResult(
        boolean allowed,
        long remainingTokens,
        long retryAfterMillis
) { }
