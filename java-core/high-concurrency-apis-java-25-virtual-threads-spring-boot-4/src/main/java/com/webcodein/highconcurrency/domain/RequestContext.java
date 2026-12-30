package com.webcodein.highconcurrency.domain;

public record RequestContext(
        String requestId,
        String tenantId,
        String tier
) {
}
