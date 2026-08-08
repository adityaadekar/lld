package vaultpassword.model;

import java.util.Objects;

public final class Secret {
    private final String id;
    private final String name;
    private final String value;

    public Secret(String id, String name, String value) {
        this.id = Objects.requireNonNull(id, "id cannot be null");
        this.name = Objects.requireNonNull(name, "name cannot be null");
        this.value = Objects.requireNonNull(value, "value cannot be null");
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String value() {
        return value;
    }
}
