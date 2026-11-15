package com.webcodein.workshop.security.passkey.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webcodein.workshop.security.passkey.service.exception.ClonedAuthenticatorException;
import com.webcodein.workshop.security.passkey.service.exception.InvalidChallengeException;
import com.webcodein.workshop.security.passkey.service.exception.InvalidSignatureException;
import com.webcodein.workshop.security.passkey.service.exception.OriginMismatchException;
import com.webcodein.workshop.security.passkey.service.exception.PasskeyException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Core cryptographic engine for WebAuthn validation.
 * Performs clientDataJSON verification, origin binding, and ECDSA P-256 assertion signature checks.
 */
@Service
public class PasskeyCryptoService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Parses clientDataJSON and verifies ceremony type, challenge, and origin.
     */
    public void verifyClientData(
            String clientDataJsonBase64,
            String expectedType,
            String expectedChallengeBase64,
            String expectedOrigin
    ) {
        try {
            byte[] decodedBytes = Base64.getUrlDecoder().decode(clientDataJsonBase64);
            String jsonString = new String(decodedBytes, StandardCharsets.UTF_8);
            JsonNode root = objectMapper.readTree(jsonString);

            String type = root.path("type").asText();
            if (!expectedType.equals(type)) {
                throw new InvalidChallengeException("Invalid WebAuthn ceremony type: expected " + expectedType + ", got " + type);
            }

            String challenge = root.path("challenge").asText();
            if (!expectedChallengeBase64.equals(challenge)) {
                throw new InvalidChallengeException("Challenge mismatch in clientDataJSON");
            }

            String origin = root.path("origin").asText();
            if (!expectedOrigin.equalsIgnoreCase(origin)) {
                throw new OriginMismatchException("Origin mismatch: expected " + expectedOrigin + ", got " + origin);
            }
        } catch (PasskeyException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidChallengeException("Malformed clientDataJSON payload: " + e.getMessage());
        }
    }

    /**
     * Verifies WebAuthn assertion signature over (authenticatorData || SHA-256(clientDataJSON)).
     */
    public void verifyAssertionSignature(
            byte[] publicKeyBytes,
            String authenticatorDataBase64,
            String clientDataJsonBase64,
            String signatureBase64
    ) {
        try {
            byte[] authData = Base64.getUrlDecoder().decode(authenticatorDataBase64);
            byte[] clientDataBytes = Base64.getUrlDecoder().decode(clientDataJsonBase64);
            byte[] signatureBytes = Base64.getUrlDecoder().decode(signatureBase64);

            // Compute SHA-256 digest of clientDataJSON
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] clientDataHash = sha256.digest(clientDataBytes);

            // Construct verification payload: authenticatorData || clientDataHash
            byte[] signedPayload = new byte[authData.length + clientDataHash.length];
            System.arraycopy(authData, 0, signedPayload, 0, authData.length);
            System.arraycopy(clientDataHash, 0, signedPayload, authData.length, clientDataHash.length);

            // Reconstruct Public Key (X.509 EC format)
            KeyFactory keyFactory = KeyFactory.getInstance("EC");
            PublicKey publicKey = keyFactory.generatePublic(new X509EncodedKeySpec(publicKeyBytes));

            // Verify ECDSA signature
            Signature verifier = Signature.getInstance("SHA256withECDSA");
            verifier.initVerify(publicKey);
            verifier.update(signedPayload);

            if (!verifier.verify(signatureBytes)) {
                throw new InvalidSignatureException("WebAuthn cryptographic assertion signature is invalid");
            }
        } catch (PasskeyException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidSignatureException("Signature verification failed: " + e.getMessage());
        }
    }

    /**
     * Parses the 32-bit big-endian signature counter from authenticatorData bytes 33-36.
     */
    public long extractSignCount(String authenticatorDataBase64) {
        try {
            byte[] authData = Base64.getUrlDecoder().decode(authenticatorDataBase64);
            if (authData.length < 37) {
                return 0;
            }
            return ((long) (authData[33] & 0xFF) << 24)
                    | ((long) (authData[34] & 0xFF) << 16)
                    | ((long) (authData[35] & 0xFF) << 8)
                    | ((long) (authData[36] & 0xFF));
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Validates sign counter monotonicity to detect cloned authenticators.
     * If both counters are non-zero, the new counter must be strictly greater than the stored counter.
     */
    public void verifySignCountMonotonicity(long previousCount, long currentCount) {
        if (previousCount > 0 && currentCount > 0 && currentCount <= previousCount) {
            throw new ClonedAuthenticatorException(
                    "Authenticator clone detected! Current signCount (" + currentCount
                            + ") is not greater than recorded signCount (" + previousCount + ")."
            );
        }
    }
}
