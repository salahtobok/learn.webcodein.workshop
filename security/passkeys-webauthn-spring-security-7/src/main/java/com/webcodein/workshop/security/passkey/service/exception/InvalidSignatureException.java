package com.webcodein.workshop.security.passkey.service.exception;

public class InvalidSignatureException extends PasskeyException {
    public InvalidSignatureException(String message) {
        super(message);
    }
}
