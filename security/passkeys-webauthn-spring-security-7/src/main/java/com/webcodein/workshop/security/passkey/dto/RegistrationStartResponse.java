package com.webcodein.workshop.security.passkey.dto;

import java.util.List;
import java.util.Map;

/**
 * PublicKeyCredentialCreationOptions structure returned to the browser for navigator.credentials.create().
 */
public record RegistrationStartResponse(
        String challengeId,
        String challenge,
        Map<String, String> rp,
        Map<String, String> user,
        List<Map<String, Object>> pubKeyCredParams,
        long timeout,
        String attestation,
        Map<String, String> authenticatorSelection
) {
    public static RegistrationStartResponse of(
            String challengeId,
            String challengeBase64,
            String rpId,
            String rpName,
            String userId,
            String username,
            String displayName,
            long timeoutMillis
    ) {
        return new RegistrationStartResponse(
                challengeId,
                challengeBase64,
                Map.of("id", rpId, "name", rpName),
                Map.of("id", userId, "name", username, "displayName", displayName),
                List.of(
                        Map.of("type", "public-key", "alg", -7),  // ES256 (P-256 with SHA-256)
                        Map.of("type", "public-key", "alg", -257) // RS256
                ),
                timeoutMillis,
                "none",
                Map.of(
                        "residentKey", "required",
                        "userVerification", "preferred",
                        "authenticatorAttachment", "platform"
                )
        );
    }
}
