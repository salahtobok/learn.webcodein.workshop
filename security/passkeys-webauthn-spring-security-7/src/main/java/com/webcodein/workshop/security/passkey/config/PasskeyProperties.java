package com.webcodein.workshop.security.passkey.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Immutable configuration properties for the WebAuthn Relying Party (RP).
 */
@ConfigurationProperties(prefix = "webcodein.passkey")
public record PasskeyProperties(
        String rpId,
        String rpName,
        String origin,
        long challengeTimeoutSeconds
) {
    public PasskeyProperties {
        if (rpId == null || rpId.isBlank()) {
            rpId = "learn.webcodein.com";
        }
        if (rpName == null || rpName.isBlank()) {
            rpName = "WebCodein Security Portal";
        }
        if (origin == null || origin.isBlank()) {
            origin = "https://learn.webcodein.com";
        }
        if (challengeTimeoutSeconds <= 0) {
            challengeTimeoutSeconds = 120;
        }
    }
}
