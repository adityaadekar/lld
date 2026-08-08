package vaultpassword.model;

import java.util.Objects;

public final class Credential {
    private final String id;
    private final String title;
    private final String domain;
    private final String siteUrl;
    private final String loginUsername;
    private final String password;

    public Credential(
            String id,
            String title,
            String domain,
            String siteUrl,
            String loginUsername,
            String password) {
        this.id = Objects.requireNonNull(id, "id cannot be null");
        this.title = Objects.requireNonNull(title, "title cannot be null");
        this.domain = Objects.requireNonNull(domain, "domain cannot be null");
        this.siteUrl = Objects.requireNonNull(siteUrl, "siteUrl cannot be null");
        this.loginUsername = Objects.requireNonNull(loginUsername, "loginUsername cannot be null");
        this.password = Objects.requireNonNull(password, "password cannot be null");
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

    public String password() {
        return password;
    }
}
