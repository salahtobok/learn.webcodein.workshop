package com.webcodein.workshop.security.passkey.unit;

import com.webcodein.workshop.security.passkey.model.PasskeyCredential;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasskeyCredentialTest {

    @Test
    @DisplayName("Should create passkey credential with valid invariants and defaults")
    void shouldCreatePasskeyWithDefaults() {
        byte[] pubKey = new byte[]{1, 2, 3};
        PasskeyCredential credential = new PasskeyCredential(
                "cred-123",
                "user-456",
                pubKey,
                null,
                0L,
                null,
                null,
                null
        );

        assertThat(credential.credentialId()).isEqualTo("cred-123");
        assertThat(credential.userHandle()).isEqualTo("user-456");
        assertThat(credential.publicKeyBytes()).isEqualTo(pubKey);
        assertThat(credential.algorithm()).isEqualTo("ES256");
        assertThat(credential.signCount()).isZero();
        assertThat(credential.transports()).contains("internal", "hybrid");
        assertThat(credential.deviceName()).isEqualTo("Passkey Device");
        assertThat(credential.createdAt()).isNotNull();
    }

    @Test
    @DisplayName("Should enforce non-null fields on creation")
    void shouldEnforceNonNullFields() {
        assertThatThrownBy(() -> new PasskeyCredential(null, "user-1", new byte[]{1}, "ES256", 0, null, null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("credentialId");

        assertThatThrownBy(() -> new PasskeyCredential("cred-1", null, new byte[]{1}, "ES256", 0, null, null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("userHandle");

        assertThatThrownBy(() -> new PasskeyCredential("cred-1", "user-1", null, "ES256", 0, null, null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("publicKeyBytes");
    }

    @Test
    @DisplayName("withSignCount should return a new immutable instance with updated counter")
    void shouldUpdateSignCountImmutably() {
        PasskeyCredential initial = new PasskeyCredential(
                "cred-1",
                "user-1",
                new byte[]{1, 2},
                "ES256",
                10L,
                Set.of("internal"),
                "MacBook Pro TouchID",
                Instant.now()
        );

        PasskeyCredential updated = initial.withSignCount(11L);

        assertThat(updated.signCount()).isEqualTo(11L);
        assertThat(initial.signCount()).isEqualTo(10L);
        assertThat(updated.credentialId()).isEqualTo(initial.credentialId());
        assertThat(updated.deviceName()).isEqualTo(initial.deviceName());
    }
}
