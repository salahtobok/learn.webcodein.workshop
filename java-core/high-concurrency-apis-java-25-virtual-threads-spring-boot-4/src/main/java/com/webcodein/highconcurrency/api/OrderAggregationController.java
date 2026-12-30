package com.webcodein.highconcurrency.api;

import com.webcodein.highconcurrency.domain.BulkheadMetrics;
import com.webcodein.highconcurrency.domain.OrderSummaryResponse;
import com.webcodein.highconcurrency.domain.RequestContext;
import com.webcodein.highconcurrency.service.BulkheadExecutor;
import com.webcodein.highconcurrency.service.OrderAggregationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderAggregationController {

    private final OrderAggregationService orderAggregationService;
    private final BulkheadExecutor bulkheadExecutor;

    public OrderAggregationController(
            OrderAggregationService orderAggregationService,
            BulkheadExecutor bulkheadExecutor) {
        this.orderAggregationService = orderAggregationService;
        this.bulkheadExecutor = bulkheadExecutor;
    }

    @GetMapping("/{orderId}/summary")
    public ResponseEntity<OrderSummaryResponse> getOrderSummary(
            @PathVariable String orderId,
            @RequestHeader(value = "X-Request-Id", required = false) String requestId,
            @RequestHeader(value = "X-Tenant-Id", defaultValue = "tenant-default") String tenantId,
            @RequestHeader(value = "X-Client-Tier", defaultValue = "standard") String tier) {
        String resolvedRequestId = (requestId != null && !requestId.isBlank())
                ? requestId
                : UUID.randomUUID().toString();
        RequestContext context = new RequestContext(resolvedRequestId, tenantId, tier);
        return ResponseEntity.ok(orderAggregationService.aggregateOrderSummary(orderId, context));
    }

    @GetMapping("/metrics")
    public ResponseEntity<BulkheadMetrics> getMetrics() {
        return ResponseEntity.ok(bulkheadExecutor.snapshot());
    }
}
