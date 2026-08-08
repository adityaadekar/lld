package vaultpassword.observer;

public final class ConsoleAuditListener implements AuditListener {
    @Override
    public void onAuditEvent(AuditEvent event) {
        System.out.println(
                "Audit: " + event.type()
                        + " user=" + event.userId()
                        + " secret=" + event.secretId()
                        + " detail=" + event.detail());
    }
}
