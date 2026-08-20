package com.dnyanesh_khandekar.Rate_Limiter_server;

import com.dnyanesh_khandekar.Rate_Limiter_server.DTO.RateLimitResult;
import com.dnyanesh_khandekar.Rate_Limiter_server.Limiter.InMemoryTokenBucketRateLimiter;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryTokenBucketRateLimiterTest {

    @Test
    void singleClient_manyThreads_shouldNotExceedCapacity() throws InterruptedException {
        long capacity = 5;
        double refillRate = 0.0001; // negligible refill during the getOrders window

        InMemoryTokenBucketRateLimiter limiter =
                new InMemoryTokenBucketRateLimiter(capacity, refillRate);

        int threadCount = 20;
        int attemptsPerThread = 5; // 100 attempts total, way more than capacity=5

        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            pool.submit(() -> {
                try {
                    startLatch.await();
                    for (int j = 0; j < attemptsPerThread; j++) {
                        RateLimitResult result = limiter.tryAcquire("client-1");
                        if (result.allowed()) {
                            successCount.incrementAndGet();
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        doneLatch.await();
        pool.shutdown();

        assertEquals(capacity, successCount.get(),
                "successCount=" + successCount.get() + " but capacity=" + capacity);
    }

    @Test
    void differentClients_shouldHaveIndependentBuckets() throws InterruptedException {
        long capacity = 5;
        double refillRate = 0.0001;

        InMemoryTokenBucketRateLimiter limiter =
                new InMemoryTokenBucketRateLimiter(capacity, refillRate);

        int threadCount = 20; // half hit client-A, half hit client-B
        int attemptsPerThread = 5;

        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);
        AtomicInteger successA = new AtomicInteger(0);
        AtomicInteger successB = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            boolean isClientA = i % 2 == 0;
            pool.submit(() -> {
                try {
                    startLatch.await();
                    for (int j = 0; j < attemptsPerThread; j++) {
                        String clientId = isClientA ? "client-A" : "client-B";
                        RateLimitResult result = limiter.tryAcquire(clientId);
                        if (result.allowed()) {
                            if (isClientA) successA.incrementAndGet();
                            else successB.incrementAndGet();
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        doneLatch.await();
        pool.shutdown();

        assertEquals(capacity, successA.get(), "client-A successCount=" + successA.get());
        assertEquals(capacity, successB.get(), "client-B successCount=" + successB.get());
    }

    @Test
    void deniedRequest_shouldHaveZeroRemainingAndPositiveRetryAfter() {
        long capacity = 2;
        double refillRate = 0.0001; // negligible refill so the bucket stays empty

        InMemoryTokenBucketRateLimiter limiter =
                new InMemoryTokenBucketRateLimiter(capacity, refillRate);

        // Drain the bucket completely
        assertTrue(limiter.tryAcquire("client-1").allowed());
        assertTrue(limiter.tryAcquire("client-1").allowed());

        // Third request should be denied
        RateLimitResult result = limiter.tryAcquire("client-1");

        assertFalse(result.allowed());
        assertEquals(0, result.remainingTokens());
        assertTrue(result.retryAfterMillis() > 0,
                "retryAfterMillis should be > 0 when denied, was " + result.retryAfterMillis());
    }

    @Test
    void remainingTokens_shouldBeConsistentUnderConcurrency() throws InterruptedException {
        // This getOrders targets the specific bug we just fixed: remainingTokens must reflect
        // the state at the moment of THIS thread's own acquire, not a value read separately
        // after another thread has already modified the bucket.
        long capacity = 50;
        double refillRate = 0.0001;

        InMemoryTokenBucketRateLimiter limiter =
                new InMemoryTokenBucketRateLimiter(capacity, refillRate);

        int threadCount = 50;
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);
        ConcurrentLinkedQueue<Long> remainingValues = new ConcurrentLinkedQueue<>();

        for (int i = 0; i < threadCount; i++) {
            pool.submit(() -> {
                try {
                    startLatch.await();
                    RateLimitResult result = limiter.tryAcquire("client-1");
                    if (result.allowed()) {
                        remainingValues.add(result.remainingTokens());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        doneLatch.await();
        pool.shutdown();

        // All 50 threads should succeed (capacity=50, exactly 50 attempts).
        // Every remainingTokens value reported must be UNIQUE — if two threads both
        // received the same remainingTokens value, it means one thread's result was
        // stale/overwritten by another thread's concurrent modification.
        long distinctValues = remainingValues.stream().distinct().count();
        assertEquals(50, remainingValues.size(), "expected 50 successful acquisitions");
        assertEquals(50, distinctValues,
                "found duplicate remainingTokens values across threads - indicates a non-atomic read");
    }
}
