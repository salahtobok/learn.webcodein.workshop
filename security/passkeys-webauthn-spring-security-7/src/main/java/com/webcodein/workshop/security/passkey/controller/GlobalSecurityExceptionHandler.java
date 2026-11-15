package com.webcodein.workshop.security.passkey.controller;

import com.webcodein.workshop.security.passkey.service.exception.ClonedAuthenticatorException;
import com.webcodein.workshop.security.passkey.service.exception.DuplicatePasskeyException;
import com.webcodein.workshop.security.passkey.service.exception.InvalidChallengeException;
import com.webcodein.workshop.security.passkey.service.exception.InvalidSignatureException;
import com.webcodein.workshop.security.passkey.service.exception.OriginMismatchException;
import com.webcodein.workshop.security.passkey.service.exception.PasskeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

/**
 * Maps WebAuthn domain security exceptions to structured RFC 7807 problem responses.
 */
@RestControllerAdvice
public class GlobalSecurityExceptionHandler {

    @ExceptionHandler(ClonedAuthenticatorException.class)
    public ResponseEntity<Map<String, Object>> handleClonedAuthenticator(ClonedAuthenticatorException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "status", 403,
                "error", "Forbidden",
                "code", "CLONED_AUTHENTICATOR_DETECTED",
                "message", ex.getMessage(),
                "timestamp", Instant.now().toString()
        ));
    }

    @ExceptionHandler(OriginMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleOriginMismatch(OriginMismatchException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "status", 400,
                "error", "Bad Request",
                "code", "ORIGIN_MISMATCH",
                "message", ex.getMessage(),
                "timestamp", Instant.now().toString()
        ));
    }

    @ExceptionHandler(InvalidChallengeException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidChallenge(InvalidChallengeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "status", 400,
                "error", "Bad Request",
                "code", "INVALID_CHALLENGE",
                "message", ex.getMessage(),
                "timestamp", Instant.now().toString()
        ));
    }

    @ExceptionHandler(InvalidSignatureException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidSignature(InvalidSignatureException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "status", 401,
                "error", "Unauthorized",
                "code", "INVALID_ASSERTION_SIGNATURE",
                "message", ex.getMessage(),
                "timestamp", Instant.now().toString()
        ));
    }

    @ExceptionHandler(DuplicatePasskeyException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicatePasskey(DuplicatePasskeyException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "status", 409,
                "error", "Conflict",
                "code", "DUPLICATE_CREDENTIAL",
                "message", ex.getMessage(),
                "timestamp", Instant.now().toString()
        ));
    }

    @ExceptionHandler(PasskeyException.class)
    public ResponseEntity<Map<String, Object>> handlePasskeyGeneral(PasskeyException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "status", 400,
                "error", "Bad Request",
                "code", "PASSKEY_ERROR",
                "message", ex.getMessage(),
                "timestamp", Instant.now().toString()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "status", 400,
                "error", "Bad Request",
                "code", "VALIDATION_FAILED",
                "message", ex.getBindingResult().getAllErrors().getFirst().getDefaultMessage(),
                "timestamp", Instant.now().toString()
        ));
    }
}
