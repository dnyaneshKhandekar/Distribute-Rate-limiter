package com.dnyanesh_khandekar.Rate_Limiter_server;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

public class RateLimiterConcurrencyTest {

    @Test
    void test1000ConcurrentRequests() throws Exception {

        int totalRequests = 1000;
        int threadCount = 100;

        String url = "http://localhost:8080/api/orders";
        String clientId = "concurrency-test";

        HttpClient httpClient = HttpClient.newHttpClient();

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        CountDownLatch startLatch =
                new CountDownLatch(1);

        CountDownLatch finishLatch =
                new CountDownLatch(totalRequests);

        List<Integer> statusCodes =
                new CopyOnWriteArrayList<>();

        System.out.println("======================================");
        System.out.println("Starting concurrency test");
        System.out.println("Total requests : " + totalRequests);
        System.out.println("Threads        : " + threadCount);
        System.out.println("Client         : " + clientId);
        System.out.println("======================================");

        for (int i = 0; i < totalRequests; i++) {

            executor.submit(() -> {

                try {

                    // Wait until all workers are ready.
                    startLatch.await();

                    HttpRequest request =
                            HttpRequest.newBuilder()
                                    .uri(URI.create(url))
                                    .header("X-API-Key", clientId)
                                    .GET()
                                    .build();

                    HttpResponse<String> response =
                            httpClient.send(
                                    request,
                                    HttpResponse.BodyHandlers.ofString()
                            );

                    statusCodes.add(response.statusCode());

                } catch (Exception e) {

                    e.printStackTrace();

                } finally {

                    finishLatch.countDown();
                }
            });
        }

        // Release all requests.
        long startTime = System.currentTimeMillis();

        System.out.println("Sending requests...");

        startLatch.countDown();

        // Wait until all requests finish.
        boolean completed =
                finishLatch.await(
                        60,
                        TimeUnit.SECONDS
                );

        long endTime = System.currentTimeMillis();

        executor.shutdown();

        if (!completed) {
            executor.shutdownNow();

            fail("Not all requests completed within 60 seconds");
        }

        // Count results.
        long allowed =
                statusCodes.stream()
                        .filter(status -> status == 200)
                        .count();

        long rejected =
                statusCodes.stream()
                        .filter(status -> status == 429)
                        .count();

        long other =
                statusCodes.stream()
                        .filter(status ->
                                status != 200 &&
                                        status != 429)
                        .count();

        System.out.println();
        System.out.println("======================================");
        System.out.println("Concurrency test completed");
        System.out.println("======================================");
        System.out.println("Total requests : " + totalRequests);
        System.out.println("Responses      : " + statusCodes.size());
        System.out.println("Allowed (200)  : " + allowed);
        System.out.println("Rejected (429) : " + rejected);
        System.out.println("Other responses: " + other);
        System.out.println("Time taken     : " +
                (endTime - startTime) + " ms");
        System.out.println("======================================");

        assertEquals(
                totalRequests,
                statusCodes.size(),
                "Some requests did not receive a response"
        );
    }
}
