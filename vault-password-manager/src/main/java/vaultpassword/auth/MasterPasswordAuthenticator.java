package vaultpassword.auth;

import java.util.Map;
import java.util.Objects;
import vaultpassword.crypto.KeyDerivationStrategy;
import vaultpassword.model.AccessPolicy;
import vaultpassword.model.VaultSession;

public final class MasterPasswordAuthenticator implements Authenticator {
    private final KeyDerivationStrategy keyDerivationStrategy;
    private final Map<String, AccessPolicy> userPolicies;
    private final char[] expectedMasterPassword;

    public MasterPasswordAuthenticator(
            KeyDerivationStrategy keyDerivationStrategy,
            Map<String, AccessPolicy> userPolicies,
            char[] expectedMasterPassword) {
        this.keyDerivationStrategy = Objects.requireNonNull(keyDerivationStrategy, "keyDerivationStrategy cannot be null");
        this.userPolicies = Map.copyOf(userPolicies);
        this.expectedMasterPassword = expectedMasterPassword.clone();
    }

    @Override
    public VaultSession authenticate(Credentials credentials) {
        Objects.requireNonNull(credentials, "credentials cannot be null");
        AccessPolicy accessPolicy = userPolicies.get(credentials.userId());
        if (accessPolicy == null) {
            throw new AuthenticationException("Unknown user: " + credentials.userId());
        }

        char[] providedPassword = credentials.masterPassword();
        if (!matches(providedPassword, expectedMasterPassword)) {
            throw new AuthenticationException("Invalid master password");
        }

        byte[] encryptionKey = keyDerivationStrategy.deriveKey(providedPassword, new byte[0]);
        return new VaultSession(credentials.userId(), accessPolicy, encryptionKey);
    }

    private boolean matches(char[] left, char[] right) {
        if (left.length != right.length) {
            return false;
        }
        int result = 0;
        for (int index = 0; index < left.length; index++) {
            result |= left[index] ^ right[index];
        }
        return result == 0;
    }
}
