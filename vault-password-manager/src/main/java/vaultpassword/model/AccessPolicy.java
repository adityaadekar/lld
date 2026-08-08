package vaultpassword.model;

public enum AccessPolicy {
    OWNER,
    EDITOR,
    VIEWER;

    public boolean canWrite() {
        return this == OWNER || this == EDITOR;
    }

    public boolean canRead() {
        return true;
    }
}
