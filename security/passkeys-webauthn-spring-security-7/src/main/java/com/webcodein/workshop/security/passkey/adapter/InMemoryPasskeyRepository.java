package com.webcodein.workshop.security.passkey.adapter;

import com.webcodein.workshop.security.passkey.model.PasskeyCredential;
import com.webcodein.workshop.security.passkey.model.UserAccount;
import com.webcodein.workshop.security.passkey.port.PasskeyRepository;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory adapter implementing PasskeyRepository.
 */
@Repository
public class InMemoryPasskeyRepository implements PasskeyRepository {

    private final Map<String, UserAccount> usersById = new ConcurrentHashMap<>();
    private final Map<String, String> usernameToId = new ConcurrentHashMap<>();
    private final Map<String, PasskeyCredential> credentialsById = new ConcurrentHashMap<>();

    @Override
    public Optional<UserAccount> findUserByUsername(String username) {
        if (username == null) return Optional.empty();
        String id = usernameToId.get(username.toLowerCase());
        if (id == null) return Optional.empty();
        return Optional.ofNullable(usersById.get(id));
    }

    @Override
    public Optional<UserAccount> findUserById(String userId) {
        if (userId == null) return Optional.empty();
        return Optional.ofNullable(usersById.get(userId));
    }

    @Override
    public void saveUser(UserAccount user) {
        usersById.put(user.userId(), user);
        usernameToId.put(user.username().toLowerCase(), user.userId());
        for (PasskeyCredential cred : user.passkeys()) {
            credentialsById.put(cred.credentialId(), cred);
        }
    }

    @Override
    public Optional<PasskeyCredential> findCredentialById(String credentialId) {
        if (credentialId == null) return Optional.empty();
        return Optional.ofNullable(credentialsById.get(credentialId));
    }

    @Override
    public void saveCredential(PasskeyCredential credential) {
        credentialsById.put(credential.credentialId(), credential);
        UserAccount user = usersById.get(credential.userHandle());
        if (user != null) {
            saveUser(user.withPasskey(credential));
        }
    }

    @Override
    public void updateCredential(PasskeyCredential credential) {
        credentialsById.put(credential.credentialId(), credential);
        UserAccount user = usersById.get(credential.userHandle());
        if (user != null) {
            saveUser(user.withPasskey(credential));
        }
    }

    public void clear() {
        usersById.clear();
        usernameToId.clear();
        credentialsById.clear();
    }
}
