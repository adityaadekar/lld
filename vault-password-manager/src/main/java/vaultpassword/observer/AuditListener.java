package vaultpassword.observer;

public interface AuditListener {
    void onAuditEvent(AuditEvent event);
}
