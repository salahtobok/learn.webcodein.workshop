package com.webcodein.workshop.security.passkey.dto;

public record AuthenticationFinishResponse(
        String status,
        String userId,
        String username,
        String sessionToken,
        long signCount,
        String message
) {
    public static AuthenticationFinishResponse success(
            String userId,
            String username,
            String sessionToken,
            long signCount
    ) {
        return new AuthenticationFinishResponse(
                "SUCCESS",
                userId,
                username,
                sessionToken,
                signCount,
                "Authentication successful."
        );
    }
}
