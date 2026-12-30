package com.webcodein.highconcurrency.service;

import com.webcodein.highconcurrency.config.ConcurrencyProperties;
import com.webcodein.highconcurrency.context.RequestScope;
import com.webcodein.highconcurrency.domain.BulkheadMetrics;
import com.webcodein.highconcurrency.domain.BulkheadSaturatedException;
import com.webcodein.highconcurrency.domain.OrderSummaryResponse;
import com.webcodein.highconcurrency.domain.RequestContext;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderAggregationServiceTest {

    @Test
    void aggregatesAllThreeDownstreamQuotesAndPropagatesScopedContext() {
        ConcurrencyProperties props = new ConcurrencyProperties(12, 200, 10);
        BulkheadExecutor bulkhead = new BulkheadExecutor(props);
        DownstreamGateway gateway = new DownstreamGateway(bulkhead, props);
        OrderAggregationService service = new OrderAggregationService(gateway, bulkhead);

        RequestContext context = new RequestContext("req-42", "acme-eu", "enterprise");
        OrderSummaryResponse response = service.aggregateOrderSummary("ORD-100", context);

        assertThat(response.orderId()).isEqualTo("ORD-100");
        assertThat(response.requestId()).isEqualTo("req-42");
        assertThat(response.tenantId()).isEqualTo("acme-eu");
        assertThat(response.quotes()).hasSize(3);
        assertThat(response.quotes())
                .allSatisfy(quote -> {
                    assertThat(quote.virtualThread()).isTrue();
                    assertThat(quote.requestId()).isEqualTo("req-42");
                    assertThat(quote.tenantId()).isEqualTo("acme-eu");
                });
        assertThat(RequestScope.CURRENT.isBound()).isFalse();
    }

    @Test
    void semaphoreBulkheadCapsInFlightDownstreamCallsUnderBurst() throws Exception {
        ConcurrencyProperties props = new ConcurrencyProperties(4, 1500, 25);
        BulkheadExecutor bulkhead = new BulkheadExecutor(props);
        DownstreamGateway gateway = new DownstreamGateway(bulkhead, props);
        OrderAggregationService service = new OrderAggregationService(gateway, bulkhead);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<OrderSummaryResponse>> futures = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                String orderId = "ORD-" + i;
                RequestContext ctx = new RequestContext("req-" + i, "tenant-" + i, "pro");
                futures.add(executor.submit(() -> service.aggregateOrderSummary(orderId, ctx)));
            }

            for (Future<OrderSummaryResponse> future : futures) {
                assertThat(future.get().quotes()).hasSize(3);
            }
        }

        BulkheadMetrics metrics = bulkhead.snapshot();
        assertThat(metrics.maxObservedInFlight()).isLessThanOrEqualTo(4);
        assertThat(metrics.availablePermits()).isEqualTo(4);
        assertThat(metrics.totalCompleted()).isEqualTo(36);
        assertThat(metrics.totalRejected()).isZero();
    }

    @Test
    void throwsBulkheadSaturatedWhenPermitTimeoutExpires() throws Exception {
        ConcurrencyProperties props = new ConcurrencyProperties(1, 30, 5);
        BulkheadExecutor bulkhead = new BulkheadExecutor(props);
        DownstreamGateway gateway = new DownstreamGateway(bulkhead, props);
        OrderAggregationService service = new OrderAggregationService(gateway, bulkhead);

        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<String> holdingTask = executor.submit(() -> bulkhead.execute(() -> {
                entered.countDown();
                release.await(5, TimeUnit.SECONDS);
                return "held";
            }));

            assertThat(entered.await(2, TimeUnit.SECONDS)).isTrue();
            assertThatThrownBy(() ->
                    service.aggregateOrderSummary("ORD-2", new RequestContext("r2", "t2", "std")))
                    .isInstanceOf(BulkheadSaturatedException.class);

            release.countDown();
            assertThat(holdingTask.get()).isEqualTo("held");
        }

        assertThat(bulkhead.snapshot().totalRejected()).isGreaterThanOrEqualTo(1L);
        assertThat(bulkhead.snapshot().availablePermits()).isEqualTo(1);
    }
}
