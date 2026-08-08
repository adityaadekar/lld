package vaultpassword.model;

import java.util.Objects;

public final class AutofillSuggestion {
    private final String id;
    private final String title;
    private final String loginUsername;
    private final String password;

    public AutofillSuggestion(String id, String title, String loginUsername, String password) {
        this.id = Objects.requireNonNull(id, "id cannot be null");
        this.title = Objects.requireNonNull(title, "title cannot be null");
        this.loginUsername = Objects.requireNonNull(loginUsername, "loginUsername cannot be null");
        this.password = Objects.requireNonNull(password, "password cannot be null");
    }

    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    public String loginUsername() {
        return loginUsername;
    }

    public String password() {
        return password;
    }
}
