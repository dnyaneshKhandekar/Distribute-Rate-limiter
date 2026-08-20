package com.dnyanesh_khandekar.Rate_Limiter_server.Config;

public record RateLimitConfig(
        long capacity,
        long refillRate
) {
    public RateLimitConfig {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be > 0, got " + capacity);
        }
        if (refillRate <= 0) {
            // Prevents division-by-zero (1000 / refillRate) in token_bucket.lua
            throw new IllegalArgumentException("refillRate must be > 0, got " + refillRate);
        }
    }
}
