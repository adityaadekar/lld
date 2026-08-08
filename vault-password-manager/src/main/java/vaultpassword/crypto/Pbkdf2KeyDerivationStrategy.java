package vaultpassword.crypto;

import java.nio.charset.StandardCharsets;
import java.security.spec.KeySpec;
import java.util.Arrays;
import java.util.Objects;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Pbkdf2KeyDerivationStrategy implements KeyDerivationStrategy {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 65_536;
    private static final int KEY_LENGTH_BITS = 256;

    private final byte[] salt;

    public Pbkdf2KeyDerivationStrategy(byte[] salt) {
        this.salt = Objects.requireNonNull(salt, "salt cannot be null").clone();
    }

    @Override
    public byte[] deriveKey(char[] masterPassword, byte[] ignoredSalt) {
        Objects.requireNonNull(masterPassword, "masterPassword cannot be null");
        try {
            KeySpec spec = new PBEKeySpec(masterPassword, salt, ITERATIONS, KEY_LENGTH_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            return factory.generateSecret(spec).getEncoded();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to derive vault key", exception);
        } finally {
            Arrays.fill(masterPassword, '\0');
        }
    }

    public static Pbkdf2KeyDerivationStrategy withDefaultSalt() {
        return new Pbkdf2KeyDerivationStrategy("vault-password-manager-salt".getBytes(StandardCharsets.UTF_8));
    }
}
