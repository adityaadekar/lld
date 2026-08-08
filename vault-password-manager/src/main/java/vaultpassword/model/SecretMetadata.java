package vaultpassword.model;

import java.time.Instant;
import java.util.Objects;

public final class SecretMetadata {
    private final String secretId;
    private final String name;
    private final String category;
    private final int version;
    private final Instant createdAt;
    private final Instant updatedAt;

    private SecretMetadata(
            String secretId,
            String name,
            String category,
            int version,
            Instant createdAt,
            Instant updatedAt) {
        this.secretId = Objects.requireNonNull(secretId, "secretId cannot be null");
        this.name = Objects.requireNonNull(name, "name cannot be null");
        this.category = Objects.requireNonNull(category, "category cannot be null");
        this.version = version;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt cannot be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt cannot be null");
    }

    public static SecretMetadata create(String secretId, String name, String category) {
        Instant now = Instant.now();
        return new SecretMetadata(secretId, name, category, 1, now, now);
    }

    public SecretMetadata nextVersion() {
        return new SecretMetadata(secretId, name, category, version + 1, createdAt, Instant.now());
    }

    public String secretId() {
        return secretId;
    }

    public String name() {
        return name;
    }

    public String category() {
        return category;
    }

    public int version() {
        return version;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
