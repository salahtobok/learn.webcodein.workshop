package com.webcodein.workshop.security.passkey.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Ephemeral challenge record issued during the WebAuthn registration ceremony.
 */
public record RegistrationChallenge(
        String challengeId,
        String challengeBase64,
        String userHandle,
        String rpId,
        String expectedOrigin,
        Instant expiresAt
) {
    public RegistrationChallenge {
        Objects.requireNonNull(challengeId, "challengeId must not be null");
        Objects.requireNonNull(challengeBase64, "challengeBase64 must not be null");
        Objects.requireNonNull(userHandle, "userHandle must not be null");
        Objects.requireNonNull(rpId, "rpId must not be null");
        Objects.requireNonNull(expectedOrigin, "expectedOrigin must not be null");
        Objects.requireNonNull(expiresAt, "expiresAt must not be null");
    }

    public boolean isExpired(Instant now) {
        return now.isAfter(expiresAt);
    }
}
