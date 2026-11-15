package com.webcodein.workshop.security.passkey.port;

import com.webcodein.workshop.security.passkey.model.PasskeyCredential;
import com.webcodein.workshop.security.passkey.model.UserAccount;

import java.util.Optional;

/**
 * Outbound persistence port for users and passkey credentials.
 */
public interface PasskeyRepository {

    Optional<UserAccount> findUserByUsername(String username);

    Optional<UserAccount> findUserById(String userId);

    void saveUser(UserAccount user);

    Optional<PasskeyCredential> findCredentialById(String credentialId);

    void saveCredential(PasskeyCredential credential);

    void updateCredential(PasskeyCredential credential);
}
