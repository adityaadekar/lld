package vaultpassword.crypto;

import java.util.Arrays;
import java.util.Base64;
import java.util.Objects;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Pbkdf2VaultKeyDeriver implements VaultKeyDeriver {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 65_536;
    private static final int KEY_LENGTH_BITS = 256;

    @Override
    public String deriveKey(String masterPassword, byte[] vaultSalt) {
        Objects.requireNonNull(masterPassword, "masterPassword cannot be null");
        Objects.requireNonNull(vaultSalt, "vaultSalt cannot be null");

        char[] passwordChars = masterPassword.toCharArray();
        try {
            PBEKeySpec spec = new PBEKeySpec(passwordChars, vaultSalt, ITERATIONS, KEY_LENGTH_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] keyBytes = factory.generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(keyBytes);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to derive vault encryption key", exception);
        } finally {
            Arrays.fill(passwordChars, '\0');
        }
    }
}
