package com.webcodein.highconcurrency.service;

import com.webcodein.highconcurrency.config.ConcurrencyProperties;
import com.webcodein.highconcurrency.domain.BulkheadMetrics;
import com.webcodein.highconcurrency.domain.BulkheadSaturatedException;
import org.springframework.stereotype.Service;

import java.util.concurrent.Callable;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class BulkheadExecutor {

    private final int maxPermits;
    private final long acquireTimeoutMs;
    private final Semaphore permits;
    private final AtomicInteger currentInFlight = new AtomicInteger();
    private final AtomicInteger maxObservedInFlight = new AtomicInteger();
    private final AtomicLong totalCompleted = new AtomicLong();
    private final AtomicLong totalRejected = new AtomicLong();

    public BulkheadExecutor(ConcurrencyProperties properties) {
        this.maxPermits = properties.maxDownstreamPermits();
        this.acquireTimeoutMs = properties.acquireTimeoutMs();
        this.permits = new Semaphore(this.maxPermits);
    }

    public <T> T execute(Callable<T> task) throws Exception {
        boolean acquired;
        try {
            acquired = permits.tryAcquire(acquireTimeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for bulkhead permit", ex);
        }

        if (!acquired) {
            totalRejected.incrementAndGet();
            throw new BulkheadSaturatedException(
                    "Downstream bulkhead saturated: no permit available within " + acquireTimeoutMs + " ms");
        }

        int active = currentInFlight.incrementAndGet();
        maxObservedInFlight.accumulateAndGet(active, Math::max);
        try {
            T result = task.call();
            totalCompleted.incrementAndGet();
            return result;
        } finally {
            currentInFlight.decrementAndGet();
            permits.release();
        }
    }

    public BulkheadMetrics snapshot() {
        return new BulkheadMetrics(
                maxPermits,
                permits.availablePermits(),
                currentInFlight.get(),
                maxObservedInFlight.get(),
                totalCompleted.get(),
                totalRejected.get()
        );
    }
}
