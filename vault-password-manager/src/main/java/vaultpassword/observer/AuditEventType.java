package vaultpassword.observer;

public enum AuditEventType {
    VAULT_UNLOCKED,
    SECRET_STORED,
    SECRET_RETRIEVED,
    SECRET_ROTATED,
    SECRET_DELETED,
    ACCESS_DENIED
}
