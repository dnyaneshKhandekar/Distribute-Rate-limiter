package com.dnyanesh_khandekar.Rate_Limiter_server.Service;

import com.dnyanesh_khandekar.Rate_Limiter_server.DTO.RateLimitResult;
import com.dnyanesh_khandekar.Rate_Limiter_server.Limiter.RateLimiter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class RateLimiterService {
    private final RateLimiter rateLimiter;

    public RateLimiterService(@Qualifier("circuitBreakingRateLimiter") RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    public RateLimitResult checkRateLimit(String clientId) {
        return rateLimiter.tryAcquire(clientId);
    }
}
