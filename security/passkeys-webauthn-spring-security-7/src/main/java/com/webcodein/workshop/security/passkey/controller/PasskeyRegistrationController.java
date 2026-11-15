package com.webcodein.workshop.security.passkey.controller;

import com.webcodein.workshop.security.passkey.dto.RegistrationFinishRequest;
import com.webcodein.workshop.security.passkey.dto.RegistrationFinishResponse;
import com.webcodein.workshop.security.passkey.dto.RegistrationStartRequest;
import com.webcodein.workshop.security.passkey.dto.RegistrationStartResponse;
import com.webcodein.workshop.security.passkey.service.PasskeyRegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST presentation layer for WebAuthn Passkey registration ceremonies.
 */
@RestController
@RequestMapping("/api/v1/auth/passkeys/register")
public class PasskeyRegistrationController {

    private final PasskeyRegistrationService registrationService;

    public PasskeyRegistrationController(PasskeyRegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/start")
    public ResponseEntity<RegistrationStartResponse> startRegistration(
            @Valid @RequestBody RegistrationStartRequest request
    ) {
        RegistrationStartResponse response = registrationService.startRegistration(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/finish")
    public ResponseEntity<RegistrationFinishResponse> finishRegistration(
            @Valid @RequestBody RegistrationFinishRequest request
    ) {
        RegistrationFinishResponse response = registrationService.finishRegistration(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
