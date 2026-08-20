package com.dnyanesh_khandekar.Rate_Limiter_server.Token_Bucket_algo;

import com.dnyanesh_khandekar.Rate_Limiter_server.DTO.RateLimitResult;


public class TokenBucket {

    private final long capacity;
    private final double refillRate;

    private double tokens;
    private long lastRefillTime;

    public TokenBucket(long capacity, double refillRate) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than 0");
        }

        if (refillRate <= 0) {
            throw new IllegalArgumentException("Refill rate must be greater than 0");
        }

        this.capacity = capacity;
        this.refillRate = refillRate;

        this.tokens = capacity;
        this.lastRefillTime = System.nanoTime();
    }

    public synchronized RateLimitResult tryAcquire() {

        refill();

        if (tokens >= 1.0) {
            tokens -= 1.0;

            return new RateLimitResult(
                    true,
                    (long) tokens,
                    0
            );
        }

        double tokensNeeded = 1.0 - tokens;

        double secondsUntilAvailable =
                tokensNeeded / refillRate;

        long retryAfterMillis =
                (long) Math.ceil(secondsUntilAvailable * 1000);

        return new RateLimitResult(
                false,
                0,
                retryAfterMillis
        );
    }

    private void refill() {
        long now = System.nanoTime();

        long elapsedNanos = now - lastRefillTime;

        if (elapsedNanos <= 0) {
            return;
        }

        double elapsedSeconds = elapsedNanos / 1_000_000_000.0;

        double tokensToAdd = elapsedSeconds * refillRate;

        tokens = Math.min(
                capacity,
                tokens + tokensToAdd
        );

        lastRefillTime = now;
    }
}