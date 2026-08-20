package com.dnyanesh_khandekar.Rate_Limiter_server.Token_Bucket_algo;

import org.junit.jupiter.api.Test;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
//import com.dnyanesh_khandekar.Rate_Limiter_server.Token_Bucket_algo.TokenBucket;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TokenBucketRaceTest {

    /*@Test
    void manyThreadsShouldNotExceedCapacity() throws InterruptedException {
        long capacity = 100L;
        TokenBucket bucket = new TokenBucket(capacity, 0.0001); // refill basically irrelevant for this getOrders

        int threadCount = 50;
        int attemptsPerThread = 10; // 50 * 10 = 500 attempts total, way more than capacity=100

        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            pool.submit(() -> {
                try {
                    startLatch.await(); // all threads wait here, then release together
                    for (int j = 0; j < attemptsPerThread; j++) {
                        if (bucket.tryAcquire()) {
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

        startLatch.countDown(); // release all threads at once — maximum contention
        doneLatch.await();
        pool.shutdown();

        // Bucket started with 100 tokens, refill is negligible during this getOrders.
        // So successCount should NEVER exceed capacity.
        assertEquals(capacity, successCount.get(),
                "successCount=" + successCount.get() + " but capacity=" + capacity);
    }
    */
}


