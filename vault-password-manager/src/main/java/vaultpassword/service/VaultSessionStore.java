package vaultpassword.service;

import vaultpassword.model.VaultSession;

public interface VaultSessionStore {
    VaultSession create(String username, String vaultEncryptionKey);

    String requireVaultKey(String sessionToken);

    void invalidate(String sessionToken);

    void invalidateAllForUser(String username);
}
