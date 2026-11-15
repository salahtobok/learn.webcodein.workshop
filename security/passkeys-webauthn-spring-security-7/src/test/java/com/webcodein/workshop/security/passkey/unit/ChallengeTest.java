package com.webcodein.workshop.security.passkey.unit;

import com.webcodein.workshop.security.passkey.model.AuthenticationChallenge;
import com.webcodein.workshop.security.passkey.model.RegistrationChallenge;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChallengeTest {

    @Test
    @DisplayName("Should detect expired registration challenge")
    void shouldDetectExpiredRegistrationChallenge() {
        Instant past = Instant.now().minusSeconds(10);
        RegistrationChallenge challenge = new RegistrationChallenge(
                "ch-1",
                "base64challenge",
                "user-1",
                "learn.webcodein.com",
                "https://learn.webcodein.com",
                past
        );

        assertThat(challenge.isExpired(Instant.now())).isTrue();
    }

    @Test
    @DisplayName("Should detect active registration challenge")
    void shouldDetectActiveRegistrationChallenge() {
        Instant future = Instant.now().plusSeconds(60);
        RegistrationChallenge challenge = new RegistrationChallenge(
                "ch-1",
                "base64challenge",
                "user-1",
                "learn.webcodein.com",
                "https://learn.webcodein.com",
                future
        );

        assertThat(challenge.isExpired(Instant.now())).isFalse();
    }

    @Test
    @DisplayName("Should enforce mandatory fields on AuthenticationChallenge")
    void shouldEnforceMandatoryFieldsOnAuthChallenge() {
        assertThatThrownBy(() -> new AuthenticationChallenge(null, "ch", "rp", "orig", Instant.now()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new AuthenticationChallenge("id", null, "rp", "orig", Instant.now()))
                .isInstanceOf(NullPointerException.class);
    }
}
