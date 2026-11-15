package com.webcodein.workshop.security.passkey.unit;

import com.webcodein.workshop.security.passkey.service.PasskeyCryptoService;
import com.webcodein.workshop.security.passkey.service.exception.ClonedAuthenticatorException;
import com.webcodein.workshop.security.passkey.service.exception.InvalidChallengeException;
import com.webcodein.workshop.security.passkey.service.exception.InvalidSignatureException;
import com.webcodein.workshop.security.passkey.service.exception.OriginMismatchException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasskeyCryptoServiceTest {

    private PasskeyCryptoService cryptoService;

    @BeforeEach
    void setUp() {
        cryptoService = new PasskeyCryptoService();
    }

    @Test
    @DisplayName("Should successfully verify clientDataJSON when type, challenge, and origin match")
    void shouldVerifyClientDataSuccessfully() {
        String json = """
                {
                    "type": "webauthn.get",
                    "challenge": "sampleChallenge123",
                    "origin": "https://learn.webcodein.com",
                    "crossOrigin": false
                }
                """;
        String base64 = Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));

        assertThatCode(() -> cryptoService.verifyClientData(
                base64,
                "webauthn.get",
                "sampleChallenge123",
                "https://learn.webcodein.com"
        )).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Should throw OriginMismatchException when client origin does not match expected Relying Party origin")
    void shouldDetectOriginMismatch() {
        String json = """
                {
                    "type": "webauthn.get",
                    "challenge": "sampleChallenge123",
                    "origin": "https://phishing-attacker.com"
                }
                """;
        String base64 = Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> cryptoService.verifyClientData(
                base64,
                "webauthn.get",
                "sampleChallenge123",
                "https://learn.webcodein.com"
        )).isInstanceOf(OriginMismatchException.class)
                .hasMessageContaining("Origin mismatch");
    }

    @Test
    @DisplayName("Should throw InvalidChallengeException when challenge in clientDataJSON does not match")
    void shouldDetectChallengeMismatch() {
        String json = """
                {
                    "type": "webauthn.get",
                    "challenge": "wrongChallenge",
                    "origin": "https://learn.webcodein.com"
                }
                """;
        String base64 = Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> cryptoService.verifyClientData(
                base64,
                "webauthn.get",
                "expectedChallenge",
                "https://learn.webcodein.com"
        )).isInstanceOf(InvalidChallengeException.class)
                .hasMessageContaining("Challenge mismatch");
    }

    @Test
    @DisplayName("Should cryptographically verify valid ECDSA P-256 WebAuthn assertion signature")
    void shouldVerifyValidAssertionSignature() throws Exception {
        // Generate real EC P-256 KeyPair
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC");
        kpg.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair keyPair = kpg.generateKeyPair();
        byte[] publicKeyBytes = keyPair.getPublic().getEncoded();

        // Sample authenticatorData (37 bytes: 32 bytes rpIdHash + 1 byte flags + 4 bytes signCount)
        byte[] authData = new byte[37];
        authData[32] = 0x05; // flags: UP (User Present) + UV (User Verified)
        authData[36] = 0x0A; // signCount = 10

        // Sample clientDataJSON
        String clientJson = "{\"type\":\"webauthn.get\",\"challenge\":\"test\"}";
        byte[] clientBytes = clientJson.getBytes(StandardCharsets.UTF_8);

        // Calculate SHA-256 digest of clientData
        byte[] clientHash = MessageDigest.getInstance("SHA-256").digest(clientBytes);

        // Sign authData || clientHash
        byte[] payload = new byte[authData.length + clientHash.length];
        System.arraycopy(authData, 0, payload, 0, authData.length);
        System.arraycopy(clientHash, 0, payload, authData.length, clientHash.length);

        Signature signer = Signature.getInstance("SHA256withECDSA");
        signer.initSign(keyPair.getPrivate());
        signer.update(payload);
        byte[] signature = signer.sign();

        String authDataBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(authData);
        String clientDataBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(clientBytes);
        String signatureBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);

        assertThatCode(() -> cryptoService.verifyAssertionSignature(
                publicKeyBytes,
                authDataBase64,
                clientDataBase64,
                signatureBase64
        )).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Should reject tampered assertion signature")
    void shouldRejectTamperedAssertionSignature() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC");
        kpg.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair keyPair = kpg.generateKeyPair();
        byte[] publicKeyBytes = keyPair.getPublic().getEncoded();

        byte[] authData = new byte[37];
        byte[] clientBytes = "{}".getBytes(StandardCharsets.UTF_8);
        byte[] fakeSignature = new byte[]{1, 2, 3, 4};

        String authDataBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(authData);
        String clientDataBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(clientBytes);
        String signatureBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(fakeSignature);

        assertThatThrownBy(() -> cryptoService.verifyAssertionSignature(
                publicKeyBytes,
                authDataBase64,
                clientDataBase64,
                signatureBase64
        )).isInstanceOf(InvalidSignatureException.class);
    }

    @Test
    @DisplayName("Should extract signCount from authenticatorData byte array")
    void shouldExtractSignCount() {
        byte[] authData = new byte[37];
        authData[33] = 0x00;
        authData[34] = 0x00;
        authData[35] = 0x01;
        authData[36] = (byte) 0xF4; // signCount = 500

        String base64 = Base64.getUrlEncoder().withoutPadding().encodeToString(authData);
        long signCount = cryptoService.extractSignCount(base64);

        assertThat(signCount).isEqualTo(500L);
    }

    @Test
    @DisplayName("Should throw ClonedAuthenticatorException when current signCount <= previous recorded signCount")
    void shouldDetectClonedAuthenticator() {
        // Monotonic increase is valid
        assertThatCode(() -> cryptoService.verifySignCountMonotonicity(10, 11)).doesNotThrowAnyException();

        // Equal counter indicates clone / replay
        assertThatThrownBy(() -> cryptoService.verifySignCountMonotonicity(10, 10))
                .isInstanceOf(ClonedAuthenticatorException.class)
                .hasMessageContaining("Authenticator clone detected");

        // Decreased counter indicates clone / replay
        assertThatThrownBy(() -> cryptoService.verifySignCountMonotonicity(15, 12))
                .isInstanceOf(ClonedAuthenticatorException.class)
                .hasMessageContaining("Authenticator clone detected");
    }
}
