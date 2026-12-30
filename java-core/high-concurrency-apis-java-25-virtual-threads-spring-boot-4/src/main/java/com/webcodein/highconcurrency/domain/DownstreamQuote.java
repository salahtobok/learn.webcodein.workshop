package com.webcodein.highconcurrency.domain;

public record DownstreamQuote(
        String serviceName,
        String status,
        long latencyMs,
        String requestId,
        String tenantId,
        boolean virtualThread
) {
}
