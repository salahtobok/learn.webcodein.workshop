package com.webcodein.workshop.security.passkey.service.exception;

public class DuplicatePasskeyException extends PasskeyException {
    public DuplicatePasskeyException(String message) {
        super(message);
    }
}
