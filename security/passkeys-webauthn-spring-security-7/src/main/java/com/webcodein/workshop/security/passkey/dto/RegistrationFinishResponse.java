package com.webcodein.workshop.security.passkey.dto;

public record RegistrationFinishResponse(
        String status,
        String credentialId,
        String username,
        String message
) {
    public static RegistrationFinishResponse success(String credentialId, String username) {
        return new RegistrationFinishResponse("SUCCESS", credentialId, username, "Passkey successfully enrolled.");
    }
}
