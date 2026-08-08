package vaultpassword.crypto;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class XorEncryptionStrategy implements EncryptionStrategy {
    @Override
    public String encrypt(String key, String plaintext) {
        byte[] encrypted = xor(plaintext.getBytes(StandardCharsets.UTF_8), key.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    @Override
    public String decrypt(String key, String ciphertext) {
        byte[] encrypted = Base64.getDecoder().decode(ciphertext);
        return new String(xor(encrypted, key.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8);
    }

    private byte[] xor(byte[] input, byte[] key) {
        byte[] output = new byte[input.length];
        for (int index = 0; index < input.length; index++) {
            output[index] = (byte) (input[index] ^ key[index % key.length]);
        }
        return output;
    }
}
