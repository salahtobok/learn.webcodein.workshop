package com.webcodein.workshop.security.passkey.service;

import com.webcodein.workshop.security.passkey.config.PasskeyProperties;
import com.webcodein.workshop.security.passkey.dto.AuthenticationFinishRequest;
import com.webcodein.workshop.security.passkey.dto.AuthenticationFinishResponse;
import com.webcodein.workshop.security.passkey.dto.AuthenticationStartRequest;
import com.webcodein.workshop.security.passkey.dto.AuthenticationStartResponse;
import com.webcodein.workshop.security.passkey.model.AuthenticationChallenge;
import com.webcodein.workshop.security.passkey.model.PasskeyCredential;
import com.webcodein.workshop.security.passkey.model.UserAccount;
import com.webcodein.workshop.security.passkey.port.PasskeyRepository;
import com.webcodein.workshop.security.passkey.service.exception.PasskeyException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Service managing WebAuthn Passkey authentication (assertion) ceremony workflows.
 */
@Service
public class PasskeyAuthenticationService {

    private final PasskeyRepository repository;
    private final ChallengeManager challengeManager;
    private final PasskeyCryptoService cryptoService;
    private final PasskeyProperties properties;

    public PasskeyAuthenticationService(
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

    public AuthenticationStartResponse startAuthentication(AuthenticationStartRequest request) {
        AuthenticationChallenge challenge = challengeManager.createAuthenticationChallenge();

        List<String> credentialIds = List.of();
        if (request != null && request.username() != null && !request.username().isBlank()) {
            credentialIds = repository.findUserByUsername(request.username().trim())
                    .map(user -> user.passkeys().stream().map(PasskeyCredential::credentialId).toList())
                    .orElse(List.of());
        }

        return AuthenticationStartResponse.of(
                challenge.challengeId(),
                challenge.challengeBase64(),
                properties.rpId(),
                properties.challengeTimeoutSeconds() * 1000,
                credentialIds
        );
    }

    public AuthenticationFinishResponse finishAuthentication(AuthenticationFinishRequest request) {
        // Step 1: Atomically consume authentication challenge (replay defense)
        AuthenticationChallenge challenge = challengeManager.consumeAuthenticationChallenge(request.challengeId());

        // Step 2: Verify clientDataJSON (type "webauthn.get", challenge, origin)
        cryptoService.verifyClientData(
                request.clientDataJSON(),
                "webauthn.get",
                challenge.challengeBase64(),
                challenge.expectedOrigin()
        );

        // Step 3: Find enrolled passkey credential
        PasskeyCredential credential = repository.findCredentialById(request.credentialId())
                .orElseThrow(() -> new PasskeyException("Passkey credential not recognized: " + request.credentialId()));

        // Step 4: Extract signature counter from authenticatorData
        long currentSignCount = cryptoService.extractSignCount(request.authenticatorData());

        // Step 5: Check counter monotonicity for clone detection
        cryptoService.verifySignCountMonotonicity(credential.signCount(), currentSignCount);

        // Step 6: Verify cryptographic assertion signature
        cryptoService.verifyAssertionSignature(
                credential.publicKeyBytes(),
                request.authenticatorData(),
                request.clientDataJSON(),
                request.signature()
        );

        // Step 7: Update stored signature counter
        if (currentSignCount > 0) {
            repository.updateCredential(credential.withSignCount(currentSignCount));
        }

        UserAccount user = repository.findUserById(credential.userHandle())
                .orElseThrow(() -> new PasskeyException("User account not found for credential"));

        String sessionToken = "pksess_" + UUID.randomUUID().toString().replace("-", "");

        return AuthenticationFinishResponse.success(
                user.userId(),
                user.username(),
                sessionToken,
                currentSignCount
        );
    }
}
