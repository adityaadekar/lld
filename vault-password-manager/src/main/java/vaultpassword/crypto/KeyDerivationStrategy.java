package vaultpassword.crypto;

public interface KeyDerivationStrategy {
    byte[] deriveKey(char[] masterPassword, byte[] salt);
}
