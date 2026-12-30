package com.webcodein.highconcurrency.domain;

import java.util.List;

public record OrderSummaryResponse(
        String orderId,
        String requestId,
        String tenantId,
        String tier,
        boolean servedOnVirtualThread,
        int availablePermitsAfter,
        List<DownstreamQuote> quotes
) {
}
