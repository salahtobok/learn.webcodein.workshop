package com.webcodein.workshop.security.passkey.model;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Domain record representing an enterprise user account enabled for passwordless authentication.
 */
public record UserAccount(
        String userId,
        String username,
        String displayName,
        List<PasskeyCredential> passkeys
) {
    public UserAccount {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(username, "username must not be null");
        if (displayName == null || displayName.isBlank()) {
            displayName = username;
        }
        passkeys = passkeys == null ? List.of() : List.copyOf(passkeys);
    }

    public UserAccount withPasskey(PasskeyCredential newCredential) {
        var updated = new java.util.ArrayList<>(passkeys);
        updated.removeIf(p -> p.credentialId().equals(newCredential.credentialId()));
        updated.add(newCredential);
        return new UserAccount(this.userId, this.username, this.displayName, Collections.unmodifiableList(updated));
    }
}
