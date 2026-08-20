package com.dnyanesh_khandekar.Rate_Limiter_server.Limiter;

import com.dnyanesh_khandekar.Rate_Limiter_server.Config.RateLimitConfig;
import com.dnyanesh_khandekar.Rate_Limiter_server.DTO.RateLimitResult;
import com.dnyanesh_khandekar.Rate_Limiter_server.Exception.RedisUnavailableException;
import com.dnyanesh_khandekar.Rate_Limiter_server.Service.RateLimitConfigProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.List;


public class RedisTokenBucketRateLimiter implements RateLimiter {

    // Standard SLF4J logger — bound to Logback by default in Spring Boot.
    private static final Logger log = LoggerFactory.getLogger(RedisTokenBucketRateLimiter.class);

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<List> script;

    private final RateLimitConfigProvider configProvider;

    @Autowired
    public RedisTokenBucketRateLimiter(
            StringRedisTemplate redisTemplate,
            RateLimitConfigProvider configProvider
    ) {
        this.redisTemplate = redisTemplate;
        this.configProvider = configProvider;


        this.script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("scripts/token_bucket.lua"));
        script.setResultType(List.class);
    }


    @Override
    @SuppressWarnings("unchecked")
    public RateLimitResult tryAcquire(String clientId) {

        RateLimitConfig config =
                configProvider.getConfig(clientId);

        long capacity = config.capacity();
        long refillRate = config.refillRate();

        String key = "rate_limit:" + clientId;

        try {

            List<Long> result = redisTemplate.execute(
                    script,
                    List.of(key),
                    String.valueOf(capacity),
                    String.valueOf(refillRate)
            );

            if (result == null || result.size() != 3) {
                throw new RedisUnavailableException(
                        "Invalid response from Redis Lua script", null
                );
            }

            boolean allowed = result.get(0) == 1;

            long remainingTokens = result.get(1);

            long retryAfterMillis = result.get(2);

            return new RateLimitResult(
                    allowed,
                    remainingTokens,
                    retryAfterMillis
            );

        } catch (RedisConnectionFailureException |
                 QueryTimeoutException e) {

            log.warn(
                    "Redis unavailable: {}",
                    e.getMessage()
            );

            throw new RedisUnavailableException(e);
        }
    }
}