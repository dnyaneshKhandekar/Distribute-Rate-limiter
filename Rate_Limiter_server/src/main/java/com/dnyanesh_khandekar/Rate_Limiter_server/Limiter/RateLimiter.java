package com.dnyanesh_khandekar.Rate_Limiter_server.Limiter;

import com.dnyanesh_khandekar.Rate_Limiter_server.DTO.RateLimitResult;

public interface RateLimiter {

    RateLimitResult tryAcquire(String clientId);
}
