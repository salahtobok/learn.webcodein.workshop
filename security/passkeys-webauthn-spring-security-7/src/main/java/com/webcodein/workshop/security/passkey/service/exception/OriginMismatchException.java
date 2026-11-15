package com.webcodein.workshop.security.passkey.service.exception;

public class OriginMismatchException extends PasskeyException {
    public OriginMismatchException(String message) {
        super(message);
    }
}
