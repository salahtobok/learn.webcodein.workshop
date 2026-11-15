package com.webcodein.workshop.security.passkey.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.webcodein.workshop.security.passkey.dto.RegistrationFinishRequest;
import com.webcodein.workshop.security.passkey.dto.RegistrationFinishResponse;
import com.webcodein.workshop.security.passkey.dto.RegistrationStartRequest;
import com.webcodein.workshop.security.passkey.dto.RegistrationStartResponse;
import com.webcodein.workshop.security.passkey.service.PasskeyRegistrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PasskeyRegistrationControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private PasskeyRegistrationService registrationService;

    @BeforeEach
    void setUp() {
        PasskeyRegistrationController controller = new PasskeyRegistrationController(registrationService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalSecurityExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/auth/passkeys/register/start should return 200 with creation options")
    void shouldReturn200OnRegisterStart() throws Exception {
        RegistrationStartResponse mockResponse = RegistrationStartResponse.of(
                "ch-123",
                "challengeBase64",
                "learn.webcodein.com",
                "WebCodein Security Portal",
                "usr-1",
                "alice",
                "Alice",
                60000
        );

        when(registrationService.startRegistration(any())).thenReturn(mockResponse);

        RegistrationStartRequest request = new RegistrationStartRequest("alice", "Alice");

        mockMvc.perform(post("/api/v1/auth/passkeys/register/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.challengeId").value("ch-123"))
                .andExpect(jsonPath("$.rp.id").value("learn.webcodein.com"))
                .andExpect(jsonPath("$.user.name").value("alice"));
    }

    @Test
    @DisplayName("POST /api/v1/auth/passkeys/register/finish should return 201 with success status")
    void shouldReturn201OnRegisterFinish() throws Exception {
        RegistrationFinishResponse mockResponse = RegistrationFinishResponse.success("cred-123", "alice");

        when(registrationService.finishRegistration(any())).thenReturn(mockResponse);

        RegistrationFinishRequest request = new RegistrationFinishRequest(
                "ch-123",
                "cred-123",
                "clientDataJSONBase64",
                "attestationObjectBase64",
                Set.of("internal"),
                "MacBook Pro"
        );

        mockMvc.perform(post("/api/v1/auth/passkeys/register/finish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.credentialId").value("cred-123"))
                .andExpect(jsonPath("$.username").value("alice"));
    }
}
