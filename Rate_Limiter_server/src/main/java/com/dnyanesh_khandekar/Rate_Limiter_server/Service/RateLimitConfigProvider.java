package com.dnyanesh_khandekar.Rate_Limiter_server.Service;

import com.dnyanesh_khandekar.Rate_Limiter_server.Config.RateLimitConfig;
import com.github.benmanes.caffeine.cache.Cache;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class RateLimitConfigProvider {

    private static final Logger log =
            LoggerFactory.getLogger(RateLimitConfigProvider.class);

    private final Cache<String, RateLimitConfig> cache;

    private final long defaultCapacity;
    private final long defaultRefillRate;

    public RateLimitConfigProvider(
            Cache<String, RateLimitConfig> cache,
            @Value("${rate-limiter.capacity}") long defaultCapacity,
            @Value("${rate-limiter.refill-rate}") long defaultRefillRate
    ) {
        this.cache = cache;
        this.defaultCapacity = defaultCapacity;
        this.defaultRefillRate = defaultRefillRate;
    }

    @PostConstruct
    void validateDefaults() {
        // Fail at application startup, not on the first incoming request.
        // Also exercises RateLimitConfig's own validation.
        new RateLimitConfig(defaultCapacity, defaultRefillRate);
    }

    public RateLimitConfig getConfig(String clientId) {

        RateLimitConfig cachedConfig = cache.getIfPresent(clientId);

        if (cachedConfig != null) {
            log.debug("Configuration cache HIT for client {}", clientId);
            return cachedConfig;
        }

        RateLimitConfig config = new RateLimitConfig(defaultCapacity, defaultRefillRate);
        cache.put(clientId, config);

        log.debug("Configuration cache MISS for client {}. Configuration loaded.", clientId);
        return config;
    }
}
