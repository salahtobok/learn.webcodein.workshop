package com.webcodein.workshop.security.passkey.model;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;

/**
 * Domain record representing an immutable Passkey (FIDO2 / WebAuthn Public Key Credential).
 * Stored server-side by the Relying Party.
 */
public record PasskeyCredential(
        String credentialId,
        String userHandle,
        byte[] publicKeyBytes,
        String algorithm,
        long signCount,
        Set<String> transports,
        String deviceName,
        Instant createdAt
) {
    public PasskeyCredential {
        Objects.requireNonNull(credentialId, "credentialId must not be null");
        Objects.requireNonNull(userHandle, "userHandle must not be null");
        Objects.requireNonNull(publicKeyBytes, "publicKeyBytes must not be null");
        if (algorithm == null || algorithm.isBlank()) {
            algorithm = "ES256";
        }
        if (transports == null) {
            transports = Set.of("internal", "hybrid");
        }
        if (deviceName == null || deviceName.isBlank()) {
            deviceName = "Passkey Device";
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    /**
     * Creates an updated copy of the credential with an incremented signature counter.
     */
    public PasskeyCredential withSignCount(long newSignCount) {
        return new PasskeyCredential(
                this.credentialId,
                this.userHandle,
                this.publicKeyBytes,
                this.algorithm,
                newSignCount,
                this.transports,
                this.deviceName,
                this.createdAt
        );
    }
}
