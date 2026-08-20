package com.dnyanesh_khandekar.Rate_Limiter_server.Limiter;

import com.dnyanesh_khandekar.Rate_Limiter_server.DTO.RateLimitResult;
import com.dnyanesh_khandekar.Rate_Limiter_server.Enum.RedisFailurePolicy;
import com.dnyanesh_khandekar.Rate_Limiter_server.Exception.RedisUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class CircuitBreakingRateLimiter implements RateLimiter {

    private static final Logger log =
            LoggerFactory.getLogger(CircuitBreakingRateLimiter.class);

    private enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    private final RateLimiter delegate;
    private final RedisFailurePolicy failurePolicy;

    private final int failureThreshold;
    private final long openDurationMillis;

    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);

    // Ensures only ONE request probes Redis while we're testing recovery —
    // everyone else keeps getting the fallback until the probe resolves.
    private final AtomicBoolean halfOpenProbeInFlight = new AtomicBoolean(false);

    private volatile State state = State.CLOSED;
    private volatile long openedAt = 0;

    public CircuitBreakingRateLimiter(
            RateLimiter delegate,
            RedisFailurePolicy failurePolicy,
            int failureThreshold,
            long openDurationMillis
    ) {
        this.delegate = delegate;
        this.failurePolicy = failurePolicy;
        this.failureThreshold = failureThreshold;
        this.openDurationMillis = openDurationMillis;
    }

    @Override
    public RateLimitResult tryAcquire(String clientId) {

        if (state == State.OPEN || state == State.HALF_OPEN) {

            long elapsed = System.currentTimeMillis() - openedAt;

            if (elapsed < openDurationMillis) {
                log.warn("Circuit OPEN. Skipping Redis call for client {}", clientId);
                return fallbackResult();
            }

            // Cooldown elapsed — try to claim the single probe slot.
            if (!halfOpenProbeInFlight.compareAndSet(false, true)) {
                log.warn(
                        "Circuit HALF_OPEN, probe already in flight. Skipping Redis call for client {}",
                        clientId
                );
                return fallbackResult();
            }

            state = State.HALF_OPEN;
            log.info("Circuit changing OPEN -> HALF_OPEN, probing with client {}", clientId);

            try {
                RateLimitResult result = delegate.tryAcquire(clientId);
                onSuccess();
                return result;
            } catch (RedisUnavailableException e) {
                onFailure();
                return fallbackResult();
            } finally {
                halfOpenProbeInFlight.set(false);
            }
        }

        // state == CLOSED
        try {
            RateLimitResult result = delegate.tryAcquire(clientId);
            onSuccess();
            return result;
        } catch (RedisUnavailableException e) {
            onFailure();
            return fallbackResult();
        }
    }

    private void onSuccess() {

        consecutiveFailures.set(0);

        if (state == State.HALF_OPEN) {
            state = State.CLOSED;
            log.info("Redis recovered. Circuit changing HALF_OPEN -> CLOSED");
        }
    }

    private void onFailure() {

        int failures = consecutiveFailures.incrementAndGet();
        log.warn("Redis failure count = {}", failures);

        if (failures >= failureThreshold) {
            state = State.OPEN;
            openedAt = System.currentTimeMillis();
            log.error("Circuit changing -> OPEN after {} failures", failures);
        }
    }

    private RateLimitResult fallbackResult() {

        if (failurePolicy == RedisFailurePolicy.FAIL_OPEN) {
            return new RateLimitResult(true, -1, 0);
        }

        return new RateLimitResult(false, 0, 1000);
    }
}