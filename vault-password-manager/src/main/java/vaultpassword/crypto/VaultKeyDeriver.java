package vaultpassword.crypto;

public interface VaultKeyDeriver {
    String deriveKey(String masterPassword, byte[] vaultSalt);
}
