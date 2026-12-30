package com.webcodein.highconcurrency;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderAggregationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /api/orders/{orderId}/summary returns 200 with 3 virtual-thread downstream quotes")
    void shouldAggregateOrderSummaryWithScopedTenantContext() throws Exception {
        mockMvc.perform(get("/api/orders/ORD-700/summary")
                        .header("X-Request-Id", "req-web-700")
                        .header("X-Tenant-Id", "finbank-dz")
                        .header("X-Client-Tier", "enterprise"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId", is("ORD-700")))
                .andExpect(jsonPath("$.requestId", is("req-web-700")))
                .andExpect(jsonPath("$.tenantId", is("finbank-dz")))
                .andExpect(jsonPath("$.tier", is("enterprise")))
                .andExpect(jsonPath("$.quotes", hasSize(3)))
                .andExpect(jsonPath("$.quotes[0].virtualThread", is(true)))
                .andExpect(jsonPath("$.quotes[0].tenantId", is("finbank-dz")))
                .andExpect(jsonPath("$.quotes[2].requestId", is("req-web-700")));
    }

    @Test
    @DisplayName("GET /api/orders/metrics exposes Semaphore bulkhead telemetry")
    void shouldExposeBulkheadMetrics() throws Exception {
        mockMvc.perform(get("/api/orders/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxPermits", is(32)));
    }

    @Test
    @DisplayName("Concurrent burst of 20 API summary requests succeeds cleanly")
    void shouldHandleConcurrentSummaryBurst() throws Exception {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Integer>> statuses = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                String orderId = "ORD-" + i;
                statuses.add(executor.submit(() ->
                        mockMvc.perform(get("/api/orders/" + orderId + "/summary")
                                        .header("X-Tenant-Id", "burst-tenant"))
                                .andReturn()
                                .getResponse()
                                .getStatus()));
            }
            for (Future<Integer> statusFuture : statuses) {
                assertThat(statusFuture.get()).isEqualTo(200);
            }
        }
    }
}
