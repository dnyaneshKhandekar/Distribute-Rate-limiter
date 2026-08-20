package com.dnyanesh_khandekar.Rate_Limiter_server;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DistributedRateLimitTest {

    @Test
    void testDistributedRateLimit() throws Exception {

        HttpClient client = HttpClient.newHttpClient();

        ExecutorService executor =
                Executors.newFixedThreadPool(100);

        List<CompletableFuture<Integer>> futures =
                new ArrayList<>();

        int totalRequests = 300;

        for (int i = 0; i < totalRequests; i++) {

            int instance = i % 3;

            int port;

            if (instance == 0) {
                port = 8081;
            } else if (instance == 1) {
                port = 8082;
            } else {
                port = 8083;
            }

            String url =
                    "http://localhost:" + port + "/api/orders";

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(URI.create(url))
                            .header("X-API-Key", "client-A")
                            .GET()
                            .build();

            CompletableFuture<Integer> future =
                    CompletableFuture.supplyAsync(() -> {

                        try {

                            HttpResponse<String> response =
                                    client.send(
                                            request,
                                            HttpResponse.BodyHandlers.ofString()
                                    );

                            return response.statusCode();

                        } catch (Exception e) {

                            e.printStackTrace();
                            return 500;
                        }

                    }, executor);

            futures.add(future);
        }

        CompletableFuture.allOf(
                futures.toArray(
                        new CompletableFuture[0]
                )
        ).join();

        int allowed = 0;
        int rejected = 0;

        for (CompletableFuture<Integer> future : futures) {

            int status = future.get();

            if (status == 200) {
                allowed++;
            }

            if (status == 429) {
                rejected++;
            }
        }

        executor.shutdown();

        System.out.println(
                "Total requests = " + totalRequests
        );

        System.out.println(
                "Allowed = " + allowed
        );

        System.out.println(
                "Rejected = " + rejected
        );

        assertEquals(300, allowed + rejected);

        assertEquals(100, allowed);

        assertEquals(200, rejected);
    }
}
