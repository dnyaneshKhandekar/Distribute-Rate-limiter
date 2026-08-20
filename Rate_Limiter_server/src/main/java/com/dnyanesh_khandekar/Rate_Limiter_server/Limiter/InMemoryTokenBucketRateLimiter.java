package com.dnyanesh_khandekar.Rate_Limiter_server.Limiter;

import com.dnyanesh_khandekar.Rate_Limiter_server.DTO.RateLimitResult;
import com.dnyanesh_khandekar.Rate_Limiter_server.Token_Bucket_algo.TokenBucket;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;


public class InMemoryTokenBucketRateLimiter implements RateLimiter {

    private final long capacity;
    private final double refillRate;

    private final ConcurrentMap<String, TokenBucket> buckets =
            new ConcurrentHashMap<>();

    public InMemoryTokenBucketRateLimiter(
            long capacity,
            double refillRate
    ) {
        this.capacity = capacity;
        this.refillRate = refillRate;
    }

    @Override
    public RateLimitResult tryAcquire(String clientId) {

        TokenBucket bucket = buckets.computeIfAbsent(
                clientId,
                id -> new TokenBucket(capacity, refillRate)
        );

        return bucket.tryAcquire();
    }
}
