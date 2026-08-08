package vaultpassword.auth;

import java.util.Objects;
import java.util.Optional;

public final class UserAuthRecord {
    private final String username;
    private final String passwordHash;
    private final byte[] authSalt;
    private final byte[] vaultSalt;

    public UserAuthRecord(String username, String passwordHash, byte[] authSalt, byte[] vaultSalt) {
        this.username = Objects.requireNonNull(username, "username cannot be null");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash cannot be null");
        this.authSalt = Objects.requireNonNull(authSalt, "authSalt cannot be null").clone();
        this.vaultSalt = Objects.requireNonNull(vaultSalt, "vaultSalt cannot be null").clone();
    }

    public String username() {
        return username;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public byte[] authSalt() {
        return authSalt.clone();
    }

    public byte[] vaultSalt() {
        return vaultSalt.clone();
    }
}
