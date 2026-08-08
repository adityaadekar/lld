package vaultpassword.model;

import java.util.Objects;

public final class VaultSession {
    private final String username;
    private final String vaultEncryptionKey;

    public VaultSession(String username, String vaultEncryptionKey) {
        this.username = Objects.requireNonNull(username, "username cannot be null");
        this.vaultEncryptionKey = Objects.requireNonNull(vaultEncryptionKey, "vaultEncryptionKey cannot be null");
    }

    public String username() {
        return username;
    }

    public String vaultEncryptionKey() {
        return vaultEncryptionKey;
    }
}
