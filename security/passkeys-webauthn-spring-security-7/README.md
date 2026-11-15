# Passkeys and WebAuthn with Spring Security 7 in Spring Boot 4

Companion code repository for the article: **"Passkeys and WebAuthn with Spring Security 7: The Complete Passwordless Authentication Guide"**.

## Architecture Overview

This project implements enterprise-grade passwordless authentication using Passkeys (FIDO2 / WebAuthn Level 3) with Spring Security 7, Spring Boot 4.0.0, and Java 25.

Key architectural features:
- **WebAuthn Ceremony Orchestration**: Complete registration (`navigator.credentials.create`) and authentication (`navigator.credentials.get`) workflows.
- **Cryptographic Assertion Verification**: Real ECDSA P-256 (ES256) signature verification over `authenticatorData || SHA-256(clientDataJSON)`.
- **Phishing Resistance & Origin Binding**: Strict server-side verification of `origin` and Relying Party ID (`rpId`) preventing credential relay attacks.
- **Authenticator Clone Detection**: Monotonic signature counter (`signCount`) tracking to detect and reject duplicated or replayed hardware credentials.
- **Single-Use Replay-Proof Challenges**: High-entropy 32-byte Base64URL cryptographic challenges with atomic consumption and TTL expiry.
- **ArchUnit 1.4.1 Governance**: Automated architectural rules ensuring package boundary compliance, controller-repository decoupling, and record immutability.

## Technology Stack

- **Java**: 25 (OpenJDK / Amazon Corretto / Eclipse Temurin)
- **Framework**: Spring Boot 4.0.0
- **Security & Crypto**: BouncyCastle 1.79, Java Security Provider (EC / SHA-256)
- **Testing**: JUnit 5, AssertJ, MockMvc, ArchUnit 1.4.1
- **Build**: Maven 3.9+

## Running Tests

Execute the full unit, MockMvc slice, cryptographic, and ArchUnit architecture test suite:

```bash
mvn clean test
```

Expected output:
```text
[INFO] Tests run: 21, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## Running the Application

```bash
./mvnw spring-boot:run
```

### 1. Start Passkey Registration
```bash
curl -i -X POST http://localhost:8080/api/v1/auth/passkeys/register/start \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice",
    "displayName": "Alice Engineer"
  }'
```

### 2. Finish Passkey Registration
```bash
curl -i -X POST http://localhost:8080/api/v1/auth/passkeys/register/finish \
  -H "Content-Type: application/json" \
  -d '{
    "challengeId": "<CHALLENGE_ID>",
    "credentialId": "cred_alice_macbook_touchid",
    "clientDataJSON": "<CLIENT_DATA_JSON_BASE64>",
    "attestationObject": "<PUBLIC_KEY_BYTES_BASE64>",
    "transports": ["internal"],
    "deviceName": "MacBook Pro TouchID"
  }'
```

### 3. Start Authentication (Login)
```bash
curl -i -X POST http://localhost:8080/api/v1/auth/passkeys/authenticate/start \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice"
  }'
```

### 4. Finish Authentication (Verify Assertion Signature)
```bash
curl -i -X POST http://localhost:8080/api/v1/auth/passkeys/authenticate/finish \
  -H "Content-Type: application/json" \
  -d '{
    "challengeId": "<CHALLENGE_ID>",
    "credentialId": "cred_alice_macbook_touchid",
    "clientDataJSON": "<CLIENT_DATA_JSON_BASE64>",
    "authenticatorData": "<AUTHENTICATOR_DATA_BASE64>",
    "signature": "<ASSERTION_SIGNATURE_BASE64>",
    "userHandle": "<USER_ID>"
  }'
```
