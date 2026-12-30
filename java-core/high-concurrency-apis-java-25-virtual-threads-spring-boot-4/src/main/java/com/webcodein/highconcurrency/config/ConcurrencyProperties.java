package com.webcodein.highconcurrency.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.concurrency")
public record ConcurrencyProperties(
        @Min(1) int maxDownstreamPermits,
        @Min(1) long acquireTimeoutMs,
        @Min(0) long downstreamLatencyMs
) {
}
