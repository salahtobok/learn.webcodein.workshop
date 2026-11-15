package com.webcodein.workshop.security.passkey.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Assertion response sent by navigator.credentials.get().
 */
public record AuthenticationFinishRequest(
        @NotBlank(message = "challengeId must not be blank")
        String challengeId,

        @NotBlank(message = "credentialId must not be blank")
        String credentialId,

        @NotBlank(message = "clientDataJSON must not be blank")
        String clientDataJSON,

        @NotBlank(message = "authenticatorData must not be blank")
        String authenticatorData,

        @NotBlank(message = "signature must not be blank")
        String signature,

        String userHandle
) {
}
