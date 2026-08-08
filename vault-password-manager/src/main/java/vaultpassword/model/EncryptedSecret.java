package vaultpassword.model;

import java.util.Arrays;
import java.util.Objects;

public final class EncryptedSecret {
    private final SecretMetadata metadata;
    private final byte[] initializationVector;
    private final byte[] ciphertext;

    public EncryptedSecret(SecretMetadata metadata, byte[] initializationVector, byte[] ciphertext) {
        this.metadata = Objects.requireNonNull(metadata, "metadata cannot be null");
        this.initializationVector = copyOf(initializationVector, "initializationVector cannot be null");
        this.ciphertext = copyOf(ciphertext, "ciphertext cannot be null");
    }

    public SecretMetadata metadata() {
        return metadata;
    }

    public byte[] initializationVector() {
        return initializationVector.clone();
    }

    public byte[] ciphertext() {
        return ciphertext.clone();
    }

    private static byte[] copyOf(byte[] value, String message) {
        return Objects.requireNonNull(value, message).clone();
    }
}
