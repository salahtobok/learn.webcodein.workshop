package com.webcodein.workshop.security.passkey.dto;

/**
 * Authentication start request.
 * Username is optional: passkeys support autofill / modal conditional UI where
 * the credential itself identifies the user (discoverable credential).
 */
public record AuthenticationStartRequest(
        String username
) {
}
