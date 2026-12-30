package com.webcodein.highconcurrency.service;

import com.webcodein.highconcurrency.config.ConcurrencyProperties;
import com.webcodein.highconcurrency.context.RequestScope;
import com.webcodein.highconcurrency.domain.DownstreamQuote;
import com.webcodein.highconcurrency.domain.RequestContext;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class DownstreamGateway {

    private final BulkheadExecutor bulkheadExecutor;
    private final long downstreamLatencyMs;

    public DownstreamGateway(BulkheadExecutor bulkheadExecutor, ConcurrencyProperties properties) {
        this.bulkheadExecutor = bulkheadExecutor;
        this.downstreamLatencyMs = properties.downstreamLatencyMs();
    }

    public DownstreamQuote fetchQuote(String serviceName, String orderId) throws Exception {
        return bulkheadExecutor.execute(() -> {
            long startNanos = System.nanoTime();
            try {
                if (downstreamLatencyMs > 0) {
                    Thread.sleep(Duration.ofMillis(downstreamLatencyMs));
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Downstream call interrupted for " + serviceName, ex);
            }

            long elapsedMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
            RequestContext ctx = RequestScope.currentOrDefault();
            return new DownstreamQuote(
                    serviceName,
                    "OK:" + orderId,
                    elapsedMs,
                    ctx.requestId(),
                    ctx.tenantId(),
                    Thread.currentThread().isVirtual()
            );
        });
    }
}
