package vaultpassword.auth;

public final class Credentials {
    private final String userId;
    private final char[] masterPassword;

    public Credentials(String userId, char[] masterPassword) {
        this.userId = userId;
        this.masterPassword = masterPassword.clone();
    }

    public String userId() {
        return userId;
    }

    public char[] masterPassword() {
        return masterPassword.clone();
    }
}
