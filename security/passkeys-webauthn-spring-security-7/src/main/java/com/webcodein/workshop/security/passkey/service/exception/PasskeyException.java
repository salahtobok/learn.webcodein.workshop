package com.webcodein.workshop.security.passkey.service.exception;

public class PasskeyException extends RuntimeException {
    public PasskeyException(String message) {
        super(message);
    }

    public PasskeyException(String message, Throwable cause) {
        super(message, cause);
    }
}
