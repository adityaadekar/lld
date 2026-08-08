package vaultpassword.model;

import java.util.Objects;

public final class StoredCredential {
    private final String id;
    private final String title;
    private final String domain;
    private final String siteUrl;
    private final String loginUsername;
    private final String encryptedPassword;
    private final String encryptionVersion;

    public StoredCredential(
            String id,
            String title,
            String domain,
            String siteUrl,
            String loginUsername,
            String encryptedPassword,
            String encryptionVersion) {
        this.id = Objects.requireNonNull(id, "id cannot be null");
        this.title = Objects.requireNonNull(title, "title cannot be null");
        this.domain = Objects.requireNonNull(domain, "domain cannot be null");
        this.siteUrl = Objects.requireNonNull(siteUrl, "siteUrl cannot be null");
        this.loginUsername = Objects.requireNonNull(loginUsername, "loginUsername cannot be null");
        this.encryptedPassword = Objects.requireNonNull(encryptedPassword, "encryptedPassword cannot be null");
        this.encryptionVersion = Objects.requireNonNull(encryptionVersion, "encryptionVersion cannot be null");
    }

    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    public String domain() {
        return domain;
    }

    public String siteUrl() {
        return siteUrl;
    }

    public String loginUsername() {
        return loginUsername;
    }

    public String encryptedPassword() {
        return encryptedPassword;
    }

    public String encryptionVersion() {
        return encryptionVersion;
    }
}
