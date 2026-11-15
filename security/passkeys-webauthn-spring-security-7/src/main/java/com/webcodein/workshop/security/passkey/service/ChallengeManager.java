package com.webcodein.workshop.security.passkey.service;

import com.webcodein.workshop.security.passkey.config.PasskeyProperties;
import com.webcodein.workshop.security.passkey.model.AuthenticationChallenge;
import com.webcodein.workshop.security.passkey.model.RegistrationChallenge;
import com.webcodein.workshop.security.passkey.service.exception.InvalidChallengeException;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages high-entropy cryptographic challenges for WebAuthn registration and authentication ceremonies.
 * Enforces single-use atomic consumption and strict TTL expiry to prevent replay attacks.
 */
@Service
public class ChallengeManager {

    private final SecureRandom secureRandom = new SecureRandom();
    private final PasskeyProperties properties;

    private final Map<String, RegistrationChallenge> registrationChallenges = new ConcurrentHashMap<>();
    private final Map<String, AuthenticationChallenge> authenticationChallenges = new ConcurrentHashMap<>();

    public ChallengeManager(PasskeyProperties properties) {
        this.properties = properties;
    }

    public RegistrationChallenge createRegistrationChallenge(String userHandle) {
        String challengeId = UUID.randomUUID().toString();
        byte[] challengeBytes = new byte[32];
        secureRandom.nextBytes(challengeBytes);
        String challengeBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(challengeBytes);

        Instant expiresAt = Instant.now().plusSeconds(properties.challengeTimeoutSeconds());
        RegistrationChallenge challenge = new RegistrationChallenge(
                challengeId,
                challengeBase64,
                userHandle,
                properties.rpId(),
                properties.origin(),
                expiresAt
        );

        registrationChallenges.put(challengeId, challenge);
        return challenge;
    }

    public RegistrationChallenge consumeRegistrationChallenge(String challengeId) {
        if (challengeId == null) {
            throw new InvalidChallengeException("Challenge ID must not be null");
        }
        RegistrationChallenge challenge = registrationChallenges.remove(challengeId);
        if (challenge == null) {
            throw new InvalidChallengeException("Registration challenge not found or already consumed: " + challengeId);
        }
        if (challenge.isExpired(Instant.now())) {
            throw new InvalidChallengeException("Registration challenge expired at: " + challenge.expiresAt());
        }
        return challenge;
    }

    public AuthenticationChallenge createAuthenticationChallenge() {
        String challengeId = UUID.randomUUID().toString();
        byte[] challengeBytes = new byte[32];
        secureRandom.nextBytes(challengeBytes);
        String challengeBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(challengeBytes);

        Instant expiresAt = Instant.now().plusSeconds(properties.challengeTimeoutSeconds());
        AuthenticationChallenge challenge = new AuthenticationChallenge(
                challengeId,
                challengeBase64,
                properties.rpId(),
                properties.origin(),
                expiresAt
        );

        authenticationChallenges.put(challengeId, challenge);
        return challenge;
    }

    public AuthenticationChallenge consumeAuthenticationChallenge(String challengeId) {
        if (challengeId == null) {
            throw new InvalidChallengeException("Challenge ID must not be null");
        }
        AuthenticationChallenge challenge = authenticationChallenges.remove(challengeId);
        if (challenge == null) {
            throw new InvalidChallengeException("Authentication challenge not found or already consumed: " + challengeId);
        }
        if (challenge.isExpired(Instant.now())) {
            throw new InvalidChallengeException("Authentication challenge expired at: " + challenge.expiresAt());
        }
        return challenge;
    }

    public void clear() {
        registrationChallenges.clear();
        authenticationChallenges.clear();
    }
}
