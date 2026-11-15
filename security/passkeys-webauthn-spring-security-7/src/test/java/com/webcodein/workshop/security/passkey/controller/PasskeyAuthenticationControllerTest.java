package com.webcodein.workshop.security.passkey.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.webcodein.workshop.security.passkey.dto.AuthenticationFinishRequest;
import com.webcodein.workshop.security.passkey.dto.AuthenticationFinishResponse;
import com.webcodein.workshop.security.passkey.dto.AuthenticationStartRequest;
import com.webcodein.workshop.security.passkey.dto.AuthenticationStartResponse;
import com.webcodein.workshop.security.passkey.service.PasskeyAuthenticationService;
import com.webcodein.workshop.security.passkey.service.exception.ClonedAuthenticatorException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PasskeyAuthenticationControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private PasskeyAuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        PasskeyAuthenticationController controller = new PasskeyAuthenticationController(authenticationService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalSecurityExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/auth/passkeys/authenticate/start should return 200 with request options")
    void shouldReturn200OnAuthStart() throws Exception {
        AuthenticationStartResponse mockResponse = AuthenticationStartResponse.of(
                "ch-auth-99",
                "authChallengeBase64",
                "learn.webcodein.com",
                60000,
                List.of("cred-123")
        );

        when(authenticationService.startAuthentication(any())).thenReturn(mockResponse);

        AuthenticationStartRequest request = new AuthenticationStartRequest("alice");

        mockMvc.perform(post("/api/v1/auth/passkeys/authenticate/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challengeId").value("ch-auth-99"))
                .andExpect(jsonPath("$.allowCredentials[0].id").value("cred-123"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/passkeys/authenticate/finish should return 200 with session token")
    void shouldReturn200OnAuthFinish() throws Exception {
        AuthenticationFinishResponse mockResponse = AuthenticationFinishResponse.success(
                "usr-1",
                "alice",
                "pksess_abcdef123456",
                12L
        );

        when(authenticationService.finishAuthentication(any())).thenReturn(mockResponse);

        AuthenticationFinishRequest request = new AuthenticationFinishRequest(
                "ch-auth-99",
                "cred-123",
                "clientDataBase64",
                "authDataBase64",
                "signatureBase64",
                "usr-1"
        );

        mockMvc.perform(post("/api/v1/auth/passkeys/authenticate/finish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.sessionToken").value("pksess_abcdef123456"))
                .andExpect(jsonPath("$.signCount").value(12));
    }

    @Test
    @DisplayName("POST /api/v1/auth/passkeys/authenticate/finish should return 403 when cloned authenticator is detected")
    void shouldReturn403WhenCloneDetected() throws Exception {
        when(authenticationService.finishAuthentication(any()))
                .thenThrow(new ClonedAuthenticatorException("Authenticator clone detected"));

        AuthenticationFinishRequest request = new AuthenticationFinishRequest(
                "ch-auth-99",
                "cred-123",
                "clientDataBase64",
                "authDataBase64",
                "signatureBase64",
                "usr-1"
        );

        mockMvc.perform(post("/api/v1/auth/passkeys/authenticate/finish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("CLONED_AUTHENTICATOR_DETECTED"))
                .andExpect(jsonPath("$.message").value("Authenticator clone detected"));
    }
}
