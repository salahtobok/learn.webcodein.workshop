package com.webcodein.workshop.security.passkey.unit;

import com.webcodein.workshop.security.passkey.adapter.InMemoryPasskeyRepository;
import com.webcodein.workshop.security.passkey.config.PasskeyProperties;
import com.webcodein.workshop.security.passkey.dto.AuthenticationFinishRequest;
import com.webcodein.workshop.security.passkey.dto.AuthenticationFinishResponse;
import com.webcodein.workshop.security.passkey.dto.AuthenticationStartRequest;
import com.webcodein.workshop.security.passkey.dto.AuthenticationStartResponse;
import com.webcodein.workshop.security.passkey.model.PasskeyCredential;
import com.webcodein.workshop.security.passkey.model.UserAccount;
import com.webcodein.workshop.security.passkey.service.ChallengeManager;
import com.webcodein.workshop.security.passkey.service.PasskeyAuthenticationService;
import com.webcodein.workshop.security.passkey.service.PasskeyCryptoService;
import com.webcodein.workshop.security.passkey.service.exception.ClonedAuthenticatorException;
import com.webcodein.workshop.security.passkey.service.exception.PasskeyException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasskeyAuthenticationServiceTest {

    private InMemoryPasskeyRepository repository;
    private ChallengeManager challengeManager;
    private PasskeyCryptoService cryptoService;
    private PasskeyProperties properties;
    private PasskeyAuthenticationService authenticationService;

    private KeyPair keyPair;
    private String credentialId;
    private String userId;

    @BeforeEach
    void setUp() throws Exception {
        repository = new InMemoryPasskeyRepository();
        properties = new PasskeyProperties(
                "learn.webcodein.com",
                "WebCodein Security Portal",
                "https://learn.webcodein.com",
                60
        );
        challengeManager = new ChallengeManager(properties);
        cryptoService = new PasskeyCryptoService();
        authenticationService = new PasskeyAuthenticationService(repository, challengeManager, cryptoService, properties);

        // Generate real EC P-256 KeyPair
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC");
        kpg.initialize(new ECGenParameterSpec("secp256r1"));
        keyPair = kpg.generateKeyPair();

        userId = "usr-charlie-99";
        credentialId = "cred-charlie-passkey-1";

        PasskeyCredential credential = new PasskeyCredential(
                credentialId,
                userId,
                keyPair.getPublic().getEncoded(),
                "ES256",
                10L, // Initial sign count = 10
                Set.of("internal"),
                "Windows Hello TPM",
                Instant.now()
        );

        UserAccount user = new UserAccount(userId, "charlie", "Charlie Admin", List.of(credential));
        repository.saveUser(user);
    }

    @Test
    @DisplayName("Should start authentication and return allowed credentials for known user")
    void shouldStartAuthenticationForKnownUser() {
        AuthenticationStartResponse response = authenticationService.startAuthentication(new AuthenticationStartRequest("charlie"));

        assertThat(response.challengeId()).isNotNull();
        assertThat(response.challenge()).isNotBlank();
        assertThat(response.allowCredentials()).hasSize(1);
        assertThat(response.allowCredentials().getFirst().get("id")).isEqualTo(credentialId);
    }

    @Test
    @DisplayName("Should successfully finish authentication ceremony with valid EC assertion signature")
    void shouldFinishAuthenticationSuccessfully() throws Exception {
        AuthenticationStartResponse startResp = authenticationService.startAuthentication(new AuthenticationStartRequest("charlie"));

        // Build authenticatorData with signCount = 11 (greater than initial 10)
        byte[] authData = new byte[37];
        authData[32] = 0x05; // flags: UP + UV
        authData[36] = 0x0B; // signCount = 11

        String clientJson = String.format(
                "{\"type\":\"webauthn.get\",\"challenge\":\"%s\",\"origin\":\"https://learn.webcodein.com\"}",
                startResp.challenge()
        );
        byte[] clientBytes = clientJson.getBytes(StandardCharsets.UTF_8);

        // Hash clientData
        byte[] clientHash = MessageDigest.getInstance("SHA-256").digest(clientBytes);

        // Sign authData || clientHash
        byte[] payload = new byte[authData.length + clientHash.length];
        System.arraycopy(authData, 0, payload, 0, authData.length);
        System.arraycopy(clientHash, 0, payload, authData.length, clientHash.length);

        Signature signer = Signature.getInstance("SHA256withECDSA");
        signer.initSign(keyPair.getPrivate());
        signer.update(payload);
        byte[] signature = signer.sign();

        AuthenticationFinishRequest finishReq = new AuthenticationFinishRequest(
                startResp.challengeId(),
                credentialId,
                Base64.getUrlEncoder().withoutPadding().encodeToString(clientBytes),
                Base64.getUrlEncoder().withoutPadding().encodeToString(authData),
                Base64.getUrlEncoder().withoutPadding().encodeToString(signature),
                userId
        );

        AuthenticationFinishResponse finishResp = authenticationService.finishAuthentication(finishReq);

        assertThat(finishResp.status()).isEqualTo("SUCCESS");
        assertThat(finishResp.userId()).isEqualTo(userId);
        assertThat(finishResp.username()).isEqualTo("charlie");
        assertThat(finishResp.sessionToken()).startsWith("pksess_");
        assertThat(finishResp.signCount()).isEqualTo(11L);

        // Check updated sign count in repository
        PasskeyCredential updated = repository.findCredentialById(credentialId).orElseThrow();
        assertThat(updated.signCount()).isEqualTo(11L);
    }

    @Test
    @DisplayName("Should reject authentication when signCount is lower than stored count (clone detection)")
    void shouldRejectClonedAuthenticatorOnFinish() throws Exception {
        AuthenticationStartResponse startResp = authenticationService.startAuthentication(new AuthenticationStartRequest("charlie"));

        // Build authenticatorData with signCount = 9 (less than initial 10)
        byte[] authData = new byte[37];
        authData[32] = 0x05;
        authData[36] = 0x09; // signCount = 9 (CLONED!)

        String clientJson = String.format(
                "{\"type\":\"webauthn.get\",\"challenge\":\"%s\",\"origin\":\"https://learn.webcodein.com\"}",
                startResp.challenge()
        );
        byte[] clientBytes = clientJson.getBytes(StandardCharsets.UTF_8);

        AuthenticationFinishRequest finishReq = new AuthenticationFinishRequest(
                startResp.challengeId(),
                credentialId,
                Base64.getUrlEncoder().withoutPadding().encodeToString(clientBytes),
                Base64.getUrlEncoder().withoutPadding().encodeToString(authData),
                Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[]{1, 2, 3}),
                userId
        );

        assertThatThrownBy(() -> authenticationService.finishAuthentication(finishReq))
                .isInstanceOf(ClonedAuthenticatorException.class)
                .hasMessageContaining("Authenticator clone detected");
    }

    @Test
    @DisplayName("Should reject authentication for unknown credential ID")
    void shouldRejectUnknownCredential() {
        AuthenticationStartResponse startResp = authenticationService.startAuthentication(null);

        String clientJson = String.format(
                "{\"type\":\"webauthn.get\",\"challenge\":\"%s\",\"origin\":\"https://learn.webcodein.com\"}",
                startResp.challenge()
        );
        byte[] clientBytes = clientJson.getBytes(StandardCharsets.UTF_8);

        AuthenticationFinishRequest finishReq = new AuthenticationFinishRequest(
                startResp.challengeId(),
                "unknown-credential-id",
                Base64.getUrlEncoder().withoutPadding().encodeToString(clientBytes),
                Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[37]),
                Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[]{1}),
                null
        );

        assertThatThrownBy(() -> authenticationService.finishAuthentication(finishReq))
                .isInstanceOf(PasskeyException.class)
                .hasMessageContaining("not recognized");
    }
}
