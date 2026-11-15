package com.webcodein.workshop.security.passkey;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Spring Boot 4 entry point demonstrating Passkeys and WebAuthn (FIDO2) passwordless
 * authentication architecture with Spring Security 7 on Java 25.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PasskeyApplication {

    public static void main(String[] args) {
        SpringApplication.run(PasskeyApplication.class, args);
    }
}
