package vaultpassword.service;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import vaultpassword.model.VaultSession;

final class InMemoryVaultSessionStore implements VaultSessionStore {
    private final Map<String, StoredSession> sessions = new ConcurrentHashMap<>();

    @Override
    public VaultSession create(String username, String vaultEncryptionKey) {
        Objects.requireNonNull(username, "username cannot be null");
        Objects.requireNonNull(vaultEncryptionKey, "vaultEncryptionKey cannot be null");

        String sessionToken = UUID.randomUUID().toString();
        sessions.put(sessionToken, new StoredSession(username, vaultEncryptionKey));
        return new VaultSession(sessionToken, username);
    }

    @Override
    public String requireVaultKey(String sessionToken) {
        StoredSession session = sessions.get(sessionToken);
        if (session == null) {
            throw new IllegalStateException("Vault is locked or session expired. Call unlock() first.");
        }
        return session.vaultEncryptionKey();
    }

    @Override
    public void invalidate(String sessionToken) {
        sessions.remove(sessionToken);
    }

    @Override
    public void invalidateAllForUser(String username) {
        sessions.entrySet().removeIf(entry -> entry.getValue().username().equals(username));
    }

    private record StoredSession(String username, String vaultEncryptionKey) {
    }
}
