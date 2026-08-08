package vaultpassword.crypto;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class AesGcmEncryptionStrategy implements EncryptionStrategy {
    public static final String VERSION = "aes-gcm-v1";

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int IV_LENGTH_BYTES = 12;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public String version() {
        return VERSION;
    }

    @Override
    public String encrypt(String key, String plaintext) {
        try {
            byte[] initializationVector = new byte[IV_LENGTH_BYTES];
            secureRandom.nextBytes(initializationVector);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    secretKey(key),
                    new GCMParameterSpec(GCM_TAG_LENGTH_BITS, initializationVector));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            byte[] payload = new byte[initializationVector.length + ciphertext.length];
            System.arraycopy(initializationVector, 0, payload, 0, initializationVector.length);
            System.arraycopy(ciphertext, 0, payload, initializationVector.length, ciphertext.length);
            return java.util.Base64.getEncoder().encodeToString(payload);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to encrypt secret with AES-GCM", exception);
        }
    }

    @Override
    public String decrypt(String key, String ciphertext) {
        try {
            byte[] payload = java.util.Base64.getDecoder().decode(ciphertext);
            byte[] initializationVector = new byte[IV_LENGTH_BYTES];
            byte[] encryptedBytes = new byte[payload.length - IV_LENGTH_BYTES];
            System.arraycopy(payload, 0, initializationVector, 0, IV_LENGTH_BYTES);
            System.arraycopy(payload, IV_LENGTH_BYTES, encryptedBytes, 0, encryptedBytes.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(
                    Cipher.DECRYPT_MODE,
                    secretKey(key),
                    new GCMParameterSpec(GCM_TAG_LENGTH_BITS, initializationVector));
            byte[] plaintext = cipher.doFinal(encryptedBytes);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to decrypt secret with AES-GCM", exception);
        }
    }

    private SecretKeySpec secretKey(String key) {
        byte[] keyBytes = java.util.Base64.getDecoder().decode(key);
        return new SecretKeySpec(keyBytes, "AES");
    }
}
