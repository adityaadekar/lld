package vaultpassword.observer;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

public final class AuditPublisher {
    private final CopyOnWriteArrayList<AuditListener> listeners = new CopyOnWriteArrayList<>();

    public void register(AuditListener listener) {
        listeners.addIfAbsent(Objects.requireNonNull(listener, "listener cannot be null"));
    }

    public void unregister(AuditListener listener) {
        listeners.remove(listener);
    }

    public void publish(AuditEvent event) {
        Objects.requireNonNull(event, "event cannot be null");
        for (AuditListener listener : listeners) {
            listener.onAuditEvent(event);
        }
    }
}
