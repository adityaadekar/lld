package vaultpassword.crypto;

public interface EncryptionStrategy {
    String encrypt(String key, String plaintext);

    String decrypt(String key, String ciphertext);
}
