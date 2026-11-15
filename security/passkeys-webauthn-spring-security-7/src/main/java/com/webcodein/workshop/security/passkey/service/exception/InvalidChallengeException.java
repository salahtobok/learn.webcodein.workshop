package com.webcodein.workshop.security.passkey.service.exception;

public class InvalidChallengeException extends PasskeyException {
    public InvalidChallengeException(String message) {
        super(message);
    }
}
