package com.dnyanesh_khandekar.Rate_Limiter_server;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RateLimitFilterIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void missingApiKey_shouldReturn400() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void withinCapacity_shouldReturn200WithRemainingHeader() throws Exception {
        // capacity=2 in your RateLimiterConfig, so first request should succeed
        mockMvc.perform(get("/api/orders").header("X-API-Key", "integration-test-client-1"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-RateLimit-Remaining"));
    }

    @Test
    void exceedingCapacity_shouldReturn429WithRetryAfter() throws Exception {
        String clientId = "integration-test-client-2";

        // capacity=2 — drain it
        mockMvc.perform(get("/api/orders").header("X-API-Key", clientId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/orders").header("X-API-Key", clientId))
                .andExpect(status().isOk());

        // third request should be denied
        mockMvc.perform(get("/api/orders").header("X-API-Key", clientId))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(result -> {
                    String retryAfter = result.getResponse().getHeader("Retry-After");
                    // must be a bare integer per RFC 9110 — this parse throws if it's not
                    Integer.parseInt(retryAfter);
                });
    }

    @Test
    void differentClients_shouldNotShareBucket() throws Exception {
        // client A drains their bucket completely
        mockMvc.perform(get("/api/orders").header("X-API-Key", "client-A-integration"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/orders").header("X-API-Key", "client-A-integration"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/orders").header("X-API-Key", "client-A-integration"))
                .andExpect(status().isTooManyRequests());

        // client B should be completely unaffected
        mockMvc.perform(get("/api/orders").header("X-API-Key", "client-B-integration"))
                .andExpect(status().isOk());
    }
}
