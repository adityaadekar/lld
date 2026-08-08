package vaultpassword.model;

import java.util.Arrays;
import java.util.Objects;

public final class VaultSession {
    private final String userId;
    private final AccessPolicy accessPolicy;
    private final byte[] encryptionKey;

    public VaultSession(String userId, AccessPolicy accessPolicy, byte[] encryptionKey) {
        this.userId = Objects.requireNonNull(userId, "userId cannot be null");
        this.accessPolicy = Objects.requireNonNull(accessPolicy, "accessPolicy cannot be null");
        this.encryptionKey = Objects.requireNonNull(encryptionKey, "encryptionKey cannot be null").clone();
    }

    public String userId() {
        return userId;
    }

    public AccessPolicy accessPolicy() {
        return accessPolicy;
    }

    public byte[] encryptionKey() {
        return encryptionKey.clone();
    }
}
