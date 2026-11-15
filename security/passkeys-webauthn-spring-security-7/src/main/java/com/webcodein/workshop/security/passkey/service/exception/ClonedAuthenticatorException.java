package com.webcodein.workshop.security.passkey.service.exception;

/**
 * Thrown when the assertion sign counter is less than or equal to the previously recorded counter,
 * indicating a cloned hardware authenticator or replay attempt.
 */
public class ClonedAuthenticatorException extends PasskeyException {
    public ClonedAuthenticatorException(String message) {
        super(message);
    }
}
