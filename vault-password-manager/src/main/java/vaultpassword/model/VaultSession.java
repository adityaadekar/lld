package vaultpassword.model;

import java.util.Objects;

public final class VaultSession {
    private final String sessionToken;
    private final String username;

    public VaultSession(String sessionToken, String username) {
        this.sessionToken = Objects.requireNonNull(sessionToken, "sessionToken cannot be null");
        this.username = Objects.requireNonNull(username, "username cannot be null");
    }

    public String sessionToken() {
        return sessionToken;
    }

    public String username() {
        return username;
    }
}
