package com.webcodein.workshop.security.passkey.controller;

import com.webcodein.workshop.security.passkey.dto.AuthenticationFinishRequest;
import com.webcodein.workshop.security.passkey.dto.AuthenticationFinishResponse;
import com.webcodein.workshop.security.passkey.dto.AuthenticationStartRequest;
import com.webcodein.workshop.security.passkey.dto.AuthenticationStartResponse;
import com.webcodein.workshop.security.passkey.service.PasskeyAuthenticationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST presentation layer for WebAuthn Passkey authentication (assertion) ceremonies.
 */
@RestController
@RequestMapping("/api/v1/auth/passkeys/authenticate")
public class PasskeyAuthenticationController {

    private final PasskeyAuthenticationService authenticationService;

    public PasskeyAuthenticationController(PasskeyAuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @PostMapping("/start")
    public ResponseEntity<AuthenticationStartResponse> startAuthentication(
            @RequestBody(required = false) AuthenticationStartRequest request
    ) {
        AuthenticationStartResponse response = authenticationService.startAuthentication(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/finish")
    public ResponseEntity<AuthenticationFinishResponse> finishAuthentication(
            @Valid @RequestBody AuthenticationFinishRequest request
    ) {
        AuthenticationFinishResponse response = authenticationService.finishAuthentication(request);
        return ResponseEntity.ok(response);
    }
}
