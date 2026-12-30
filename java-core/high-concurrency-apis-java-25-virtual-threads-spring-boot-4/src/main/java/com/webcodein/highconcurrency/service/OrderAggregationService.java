package com.webcodein.highconcurrency.service;

import com.webcodein.highconcurrency.context.RequestScope;
import com.webcodein.highconcurrency.domain.BulkheadSaturatedException;
import com.webcodein.highconcurrency.domain.DownstreamQuote;
import com.webcodein.highconcurrency.domain.OrderSummaryResponse;
import com.webcodein.highconcurrency.domain.RequestContext;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@Service
public class OrderAggregationService {

    private static final List<String> DOWNSTREAM_SERVICES = List.of("inventory", "pricing", "fraud");

    private final DownstreamGateway downstreamGateway;
    private final BulkheadExecutor bulkheadExecutor;

    public OrderAggregationService(DownstreamGateway downstreamGateway, BulkheadExecutor bulkheadExecutor) {
        this.downstreamGateway = downstreamGateway;
        this.bulkheadExecutor = bulkheadExecutor;
    }

    public OrderSummaryResponse aggregateOrderSummary(String orderId, RequestContext context) {
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("orderId must not be blank");
        }

        try {
            return RequestScope.runWithContext(context, () -> fanOut(orderId, context));
        } catch (BulkheadSaturatedException | IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to aggregate order summary for " + orderId, ex);
        }
    }

    private OrderSummaryResponse fanOut(String orderId, RequestContext context) throws Exception {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<DownstreamQuote>> futures = DOWNSTREAM_SERVICES.stream()
                    .map(service -> executor.submit(() ->
                            RequestScope.runWithContext(context, () -> downstreamGateway.fetchQuote(service, orderId))))
                    .toList();

            List<DownstreamQuote> quotes = new java.util.ArrayList<>(futures.size());
            for (Future<DownstreamQuote> future : futures) {
                quotes.add(awaitFuture(future));
            }

            return new OrderSummaryResponse(
                    orderId,
                    context.requestId(),
                    context.tenantId(),
                    context.tier(),
                    Thread.currentThread().isVirtual(),
                    bulkheadExecutor.snapshot().availablePermits(),
                    List.copyOf(quotes)
            );
        }
    }

    private DownstreamQuote awaitFuture(Future<DownstreamQuote> future) throws Exception {
        try {
            return future.get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Order aggregation interrupted", ex);
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof BulkheadSaturatedException saturated) {
                throw saturated;
            }
            if (ex.getCause() instanceof Exception checked) {
                throw checked;
            }
            throw new IllegalStateException("Unexpected error in downstream task", ex.getCause());
        }
    }
}
