package com.webcodein.workshop.security.passkey.service;

import com.webcodein.workshop.security.passkey.config.PasskeyProperties;
import com.webcodein.workshop.security.passkey.dto.RegistrationFinishRequest;
import com.webcodein.workshop.security.passkey.dto.RegistrationFinishResponse;
import com.webcodein.workshop.security.passkey.dto.RegistrationStartRequest;
import com.webcodein.workshop.security.passkey.dto.RegistrationStartResponse;
import com.webcodein.workshop.security.passkey.model.PasskeyCredential;
import com.webcodein.workshop.security.passkey.model.RegistrationChallenge;
import com.webcodein.workshop.security.passkey.model.UserAccount;
import com.webcodein.workshop.security.passkey.port.PasskeyRepository;
import com.webcodein.workshop.security.passkey.service.exception.DuplicatePasskeyException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

/**
 * Service managing WebAuthn Passkey registration ceremony workflows.
 */
@Service
public class PasskeyRegistrationService {

    private final PasskeyRepository repository;
    private final ChallengeManager challengeManager;
    private final PasskeyCryptoService cryptoService;
    private final PasskeyProperties properties;

    public PasskeyRegistrationService(
            PasskeyRepository repository,
            ChallengeManager challengeManager,
            PasskeyCryptoService cryptoService,
            PasskeyProperties properties
    ) {
        this.repository = repository;
        this.challengeManager = challengeManager;
        this.cryptoService = cryptoService;
        this.properties = properties;
    }

    public RegistrationStartResponse startRegistration(RegistrationStartRequest request) {
        String username = request.username().trim();
        UserAccount user = repository.findUserByUsername(username)
                .orElseGet(() -> {
                    String userId = UUID.randomUUID().toString();
                    String displayName = request.displayName() != null ? request.displayName().trim() : username;
                    UserAccount newUser = new UserAccount(userId, username, displayName, List.of());
                    repository.saveUser(newUser);
                    return newUser;
                });

        RegistrationChallenge challenge = challengeManager.createRegistrationChallenge(user.userId());

        return RegistrationStartResponse.of(
                challenge.challengeId(),
                challenge.challengeBase64(),
                properties.rpId(),
                properties.rpName(),
                user.userId(),
                user.username(),
                user.displayName(),
                properties.challengeTimeoutSeconds() * 1000
        );
    }

    public RegistrationFinishResponse finishRegistration(RegistrationFinishRequest request) {
        // Step 1: Atomically consume registration challenge (prevents replay)
        RegistrationChallenge challenge = challengeManager.consumeRegistrationChallenge(request.challengeId());

        // Step 2: Verify clientDataJSON (type "webauthn.create", challenge, origin)
        cryptoService.verifyClientData(
                request.clientDataJSON(),
                "webauthn.create",
                challenge.challengeBase64(),
                challenge.expectedOrigin()
        );

        // Step 3: Prevent duplicate credential registration
        if (repository.findCredentialById(request.credentialId()).isPresent()) {
            throw new DuplicatePasskeyException("Passkey credential ID already enrolled: " + request.credentialId());
        }

        // Step 4: Extract public key bytes (encoded in attestationObject or raw payload)
        byte[] publicKeyBytes = Base64.getUrlDecoder().decode(request.attestationObject());

        PasskeyCredential credential = new PasskeyCredential(
                request.credentialId(),
                challenge.userHandle(),
                publicKeyBytes,
                "ES256",
                0L,
                request.transports(),
                request.deviceName() != null ? request.deviceName() : "Platform Authenticator",
                Instant.now()
        );

        repository.saveCredential(credential);

        UserAccount user = repository.findUserById(challenge.userHandle()).orElseThrow();
        return RegistrationFinishResponse.success(credential.credentialId(), user.username());
    }
}
