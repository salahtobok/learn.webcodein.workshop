package com.webcodein.workshop.security.passkey.unit;

import com.webcodein.workshop.security.passkey.config.PasskeyProperties;
import com.webcodein.workshop.security.passkey.model.AuthenticationChallenge;
import com.webcodein.workshop.security.passkey.model.RegistrationChallenge;
import com.webcodein.workshop.security.passkey.service.ChallengeManager;
import com.webcodein.workshop.security.passkey.service.exception.InvalidChallengeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChallengeManagerTest {

    private ChallengeManager challengeManager;

    @BeforeEach
    void setUp() {
        PasskeyProperties properties = new PasskeyProperties(
                "learn.webcodein.com",
                "WebCodein Security Portal",
                "https://learn.webcodein.com",
                60
        );
        challengeManager = new ChallengeManager(properties);
    }

    @Test
    @DisplayName("Should create high-entropy registration challenge and allow single-use consumption")
    void shouldCreateAndConsumeRegistrationChallenge() {
        RegistrationChallenge challenge = challengeManager.createRegistrationChallenge("user-1");

        assertThat(challenge.challengeId()).isNotNull();
        assertThat(challenge.challengeBase64()).hasSizeGreaterThanOrEqualTo(40);
        assertThat(challenge.userHandle()).isEqualTo("user-1");

        RegistrationChallenge consumed = challengeManager.consumeRegistrationChallenge(challenge.challengeId());
        assertThat(consumed.challengeId()).isEqualTo(challenge.challengeId());

        // Replay attempt must fail
        assertThatThrownBy(() -> challengeManager.consumeRegistrationChallenge(challenge.challengeId()))
                .isInstanceOf(InvalidChallengeException.class)
                .hasMessageContaining("not found or already consumed");
    }

    @Test
    @DisplayName("Should create authentication challenge and prevent reuse")
    void shouldCreateAndConsumeAuthenticationChallenge() {
        AuthenticationChallenge challenge = challengeManager.createAuthenticationChallenge();

        assertThat(challenge.challengeId()).isNotNull();
        assertThat(challenge.challengeBase64()).isNotBlank();

        AuthenticationChallenge consumed = challengeManager.consumeAuthenticationChallenge(challenge.challengeId());
        assertThat(consumed.challengeId()).isEqualTo(challenge.challengeId());

        // Replay attempt must fail
        assertThatThrownBy(() -> challengeManager.consumeAuthenticationChallenge(challenge.challengeId()))
                .isInstanceOf(InvalidChallengeException.class)
                .hasMessageContaining("not found or already consumed");
    }

    @Test
    @DisplayName("Should reject null challenge ID")
    void shouldRejectNullChallengeId() {
        assertThatThrownBy(() -> challengeManager.consumeRegistrationChallenge(null))
                .isInstanceOf(InvalidChallengeException.class)
                .hasMessageContaining("must not be null");

        assertThatThrownBy(() -> challengeManager.consumeAuthenticationChallenge(null))
                .isInstanceOf(InvalidChallengeException.class)
                .hasMessageContaining("must not be null");
    }
}
