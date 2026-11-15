package com.webcodein.workshop.security.passkey.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Set;

/**
 * Payload sent by the browser following navigator.credentials.create().
 */
public record RegistrationFinishRequest(
        @NotBlank(message = "challengeId must not be blank")
        String challengeId,

        @NotBlank(message = "credentialId must not be blank")
        String credentialId,

        @NotBlank(message = "clientDataJSON must not be blank")
        String clientDataJSON,

        @NotBlank(message = "attestationObject must not be blank")
        String attestationObject,

        Set<String> transports,
        String deviceName
) {
}
