package vaultpassword.crypto;

public interface EncryptionStrategy {
    EncryptedPayload encrypt(byte[] key, String plaintext);

    String decrypt(byte[] key, EncryptedPayload payload);

    final class EncryptedPayload {
        private final byte[] initializationVector;
        private final byte[] ciphertext;

        public EncryptedPayload(byte[] initializationVector, byte[] ciphertext) {
            this.initializationVector = initializationVector.clone();
            this.ciphertext = ciphertext.clone();
        }

        public byte[] initializationVector() {
            return initializationVector.clone();
        }

        public byte[] ciphertext() {
            return ciphertext.clone();
        }
    }
}
