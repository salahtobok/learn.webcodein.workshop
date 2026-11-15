package com.webcodein.workshop.security.passkey.dto;

import jakarta.validation.constraints.NotBlank;

public record RegistrationStartRequest(
        @NotBlank(message = "username must not be blank")
        String username,
        String displayName
) {
}
