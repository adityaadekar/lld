package vaultpassword.crypto;

public interface EncryptionStrategy {
    String version();

    String encrypt(String key, String plaintext);

    String decrypt(String key, String ciphertext);
}
