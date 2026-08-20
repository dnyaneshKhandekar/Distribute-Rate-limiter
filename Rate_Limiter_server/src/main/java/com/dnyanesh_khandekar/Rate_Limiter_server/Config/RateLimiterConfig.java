package com.dnyanesh_khandekar.Rate_Limiter_server.Config;

import com.dnyanesh_khandekar.Rate_Limiter_server.Enum.RedisFailurePolicy;
import com.dnyanesh_khandekar.Rate_Limiter_server.Filter.RateLimitFilter;
import com.dnyanesh_khandekar.Rate_Limiter_server.Limiter.CircuitBreakingRateLimiter;
import com.dnyanesh_khandekar.Rate_Limiter_server.Limiter.RateLimiter;
import com.dnyanesh_khandekar.Rate_Limiter_server.Limiter.RedisTokenBucketRateLimiter;
import com.dnyanesh_khandekar.Rate_Limiter_server.Service.RateLimitConfigProvider;
import com.dnyanesh_khandekar.Rate_Limiter_server.Service.RateLimiterService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class RateLimiterConfig {

    @Bean("redisTokenBucketRateLimiter")
    public RateLimiter redisTokenBucketRateLimiter(
            StringRedisTemplate redisTemplate,
            RateLimitConfigProvider configProvider
    ) {
        return new RedisTokenBucketRateLimiter(
                redisTemplate,
                configProvider
        );
    }

    @Bean("circuitBreakingRateLimiter")
    public RateLimiter circuitBreakingRateLimiter(
            @Qualifier("redisTokenBucketRateLimiter")
            RateLimiter redisRateLimiter,

            @Value("${rate-limit.redis.failure-policy}")
            RedisFailurePolicy failurePolicy,

            @Value("${rate-limit.circuit.failure-threshold}")
            int failureThreshold,

            @Value("${rate-limit.circuit.open-duration-ms}")
            long openDurationMillis
    ) {
        return new CircuitBreakingRateLimiter(
                redisRateLimiter,
                failurePolicy,
                failureThreshold,
                openDurationMillis
        );
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> registerRateLimitFilter(
            RateLimiterService rateLimiterService
    ) {
        FilterRegistrationBean<RateLimitFilter> registration =
                new FilterRegistrationBean<>();

        registration.setFilter(
                new RateLimitFilter(rateLimiterService)
        );

        registration.addUrlPatterns("/api/*");
        registration.setOrder(1);

        return registration;
    }
}
