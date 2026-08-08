package vaultpassword.model;

import java.util.Objects;

public final class StoredSecret {
    private final String id;
    private final String name;
    private final String encryptedValue;

    public StoredSecret(String id, String name, String encryptedValue) {
        this.id = Objects.requireNonNull(id, "id cannot be null");
        this.name = Objects.requireNonNull(name, "name cannot be null");
        this.encryptedValue = Objects.requireNonNull(encryptedValue, "encryptedValue cannot be null");
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String encryptedValue() {
        return encryptedValue;
    }
}
