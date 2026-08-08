package vaultpassword.model;

import java.util.Objects;

public final class SecretEntry {
    private final SecretMetadata metadata;
    private final String plaintext;

    private SecretEntry(SecretMetadata metadata, String plaintext) {
        this.metadata = Objects.requireNonNull(metadata, "metadata cannot be null");
        this.plaintext = Objects.requireNonNull(plaintext, "plaintext cannot be null");
    }

    public static SecretEntry of(SecretMetadata metadata, String plaintext) {
        return new SecretEntry(metadata, plaintext);
    }

    public static Builder builder(String secretId, String name) {
        return new Builder(secretId, name);
    }

    public SecretMetadata metadata() {
        return metadata;
    }

    public String plaintext() {
        return plaintext;
    }

    public static final class Builder {
        private final String secretId;
        private final String name;
        private String category = "general";
        private String plaintext = "";

        private Builder(String secretId, String name) {
            this.secretId = Objects.requireNonNull(secretId, "secretId cannot be null");
            this.name = Objects.requireNonNull(name, "name cannot be null");
        }

        public Builder category(String category) {
            this.category = Objects.requireNonNull(category, "category cannot be null");
            return this;
        }

        public Builder plaintext(String plaintext) {
            this.plaintext = Objects.requireNonNull(plaintext, "plaintext cannot be null");
            return this;
        }

        public SecretEntry build() {
            return new SecretEntry(SecretMetadata.create(secretId, name, category), plaintext);
        }
    }
}
