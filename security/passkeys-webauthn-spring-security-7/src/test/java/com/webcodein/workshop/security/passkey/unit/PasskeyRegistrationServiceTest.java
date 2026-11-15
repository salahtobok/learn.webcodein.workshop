package com.webcodein.workshop.security.passkey.unit;

import com.webcodein.workshop.security.passkey.adapter.InMemoryPasskeyRepository;
import com.webcodein.workshop.security.passkey.config.PasskeyProperties;
import com.webcodein.workshop.security.passkey.dto.RegistrationFinishRequest;
import com.webcodein.workshop.security.passkey.dto.RegistrationFinishResponse;
import com.webcodein.workshop.security.passkey.dto.RegistrationStartRequest;
import com.webcodein.workshop.security.passkey.dto.RegistrationStartResponse;
import com.webcodein.workshop.security.passkey.model.PasskeyCredential;
import com.webcodein.workshop.security.passkey.service.ChallengeManager;
import com.webcodein.workshop.security.passkey.service.PasskeyCryptoService;
import com.webcodein.workshop.security.passkey.service.PasskeyRegistrationService;
import com.webcodein.workshop.security.passkey.service.exception.DuplicatePasskeyException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasskeyRegistrationServiceTest {

    private InMemoryPasskeyRepository repository;
    private ChallengeManager challengeManager;
    private PasskeyCryptoService cryptoService;
    private PasskeyProperties properties;
    private PasskeyRegistrationService registrationService;

    @BeforeEach
    void setUp() {
        repository = new InMemoryPasskeyRepository();
        properties = new PasskeyProperties(
                "learn.webcodein.com",
                "WebCodein Security Portal",
                "https://learn.webcodein.com",
                60
        );
        challengeManager = new ChallengeManager(properties);
        cryptoService = new PasskeyCryptoService();
        registrationService = new PasskeyRegistrationService(repository, challengeManager, cryptoService, properties);
    }

    @Test
    @DisplayName("Should execute registration start ceremony and generate options")
    void shouldStartRegistration() {
        RegistrationStartRequest request = new RegistrationStartRequest("alice", "Alice Engineer");
        RegistrationStartResponse response = registrationService.startRegistration(request);

        assertThat(response.challengeId()).isNotNull();
        assertThat(response.challenge()).isNotBlank();
        assertThat(response.rp().get("id")).isEqualTo("learn.webcodein.com");
        assertThat(response.user().get("name")).isEqualTo("alice");
        assertThat(response.pubKeyCredParams()).isNotEmpty();
    }

    @Test
    @DisplayName("Should execute registration finish ceremony and store enrolled passkey")
    void shouldFinishRegistration() {
        // Step 1: Start ceremony
        RegistrationStartRequest startReq = new RegistrationStartRequest("alice", "Alice Engineer");
        RegistrationStartResponse startResp = registrationService.startRegistration(startReq);

        // Step 2: Prepare clientDataJSON
        String clientJson = String.format(
                "{\"type\":\"webauthn.create\",\"challenge\":\"%s\",\"origin\":\"https://learn.webcodein.com\"}",
                startResp.challenge()
        );
        String clientDataJsonBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(clientJson.getBytes(StandardCharsets.UTF_8));
        String rawPubKeyBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[]{1, 2, 3, 4, 5});

        RegistrationFinishRequest finishReq = new RegistrationFinishRequest(
                startResp.challengeId(),
                "cred-alice-touchid-1",
                clientDataJsonBase64,
                rawPubKeyBase64,
                Set.of("internal"),
                "Apple MacBook TouchID"
        );

        RegistrationFinishResponse finishResp = registrationService.finishRegistration(finishReq);

        assertThat(finishResp.status()).isEqualTo("SUCCESS");
        assertThat(finishResp.credentialId()).isEqualTo("cred-alice-touchid-1");
        assertThat(finishResp.username()).isEqualTo("alice");

        // Verify stored in repository
        PasskeyCredential stored = repository.findCredentialById("cred-alice-touchid-1").orElseThrow();
        assertThat(stored.userHandle()).isEqualTo(startResp.user().get("id"));
        assertThat(stored.deviceName()).isEqualTo("Apple MacBook TouchID");
    }

    @Test
    @DisplayName("Should reject duplicate passkey enrollment")
    void shouldRejectDuplicatePasskey() {
        RegistrationStartResponse startResp = registrationService.startRegistration(new RegistrationStartRequest("bob", "Bob"));

        String clientJson = String.format(
                "{\"type\":\"webauthn.create\",\"challenge\":\"%s\",\"origin\":\"https://learn.webcodein.com\"}",
                startResp.challenge()
        );
        String clientDataJsonBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(clientJson.getBytes(StandardCharsets.UTF_8));
        String rawPubKeyBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[]{1, 2, 3});

        RegistrationFinishRequest finishReq = new RegistrationFinishRequest(
                startResp.challengeId(),
                "cred-bob-yubikey",
                clientDataJsonBase64,
                rawPubKeyBase64,
                Set.of("usb"),
                "YubiKey 5C NFC"
        );

        registrationService.finishRegistration(finishReq);

        // Second enrollment with same credential ID must throw DuplicatePasskeyException
        RegistrationStartResponse secondStart = registrationService.startRegistration(new RegistrationStartRequest("bob", "Bob"));
        String secondClientJson = String.format(
                "{\"type\":\"webauthn.create\",\"challenge\":\"%s\",\"origin\":\"https://learn.webcodein.com\"}",
                secondStart.challenge()
        );
        String secondClientDataBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(secondClientJson.getBytes(StandardCharsets.UTF_8));

        RegistrationFinishRequest duplicateReq = new RegistrationFinishRequest(
                secondStart.challengeId(),
                "cred-bob-yubikey",
                secondClientDataBase64,
                rawPubKeyBase64,
                Set.of("usb"),
                "YubiKey 5C NFC"
        );

        assertThatThrownBy(() -> registrationService.finishRegistration(duplicateReq))
                .isInstanceOf(DuplicatePasskeyException.class)
                .hasMessageContaining("already enrolled");
    }
}
