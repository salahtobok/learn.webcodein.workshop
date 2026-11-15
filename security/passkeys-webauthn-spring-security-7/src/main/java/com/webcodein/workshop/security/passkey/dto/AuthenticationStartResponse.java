package com.webcodein.workshop.security.passkey.dto;

import java.util.List;
import java.util.Map;

/**
 * PublicKeyCredentialRequestOptions returned to the browser for navigator.credentials.get().
 */
public record AuthenticationStartResponse(
        String challengeId,
        String challenge,
        String rpId,
        long timeout,
        String userVerification,
        List<Map<String, String>> allowCredentials
) {
    public static AuthenticationStartResponse of(
            String challengeId,
            String challengeBase64,
            String rpId,
            long timeoutMillis,
            List<String> credentialIds
    ) {
        List<Map<String, String>> allowList = (credentialIds == null || credentialIds.isEmpty())
                ? List.of()
                : credentialIds.stream()
                .map(id -> Map.of("type", "public-key", "id", id))
                .toList();

        return new AuthenticationStartResponse(
                challengeId,
                challengeBase64,
                rpId,
                timeoutMillis,
                "preferred",
                allowList
        );
    }
}
