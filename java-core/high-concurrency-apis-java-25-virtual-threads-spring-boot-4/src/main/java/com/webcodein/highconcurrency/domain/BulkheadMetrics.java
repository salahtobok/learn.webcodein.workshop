package com.webcodein.highconcurrency.domain;

public record BulkheadMetrics(
        int maxPermits,
        int availablePermits,
        int currentInFlight,
        int maxObservedInFlight,
        long totalCompleted,
        long totalRejected
) {
}
