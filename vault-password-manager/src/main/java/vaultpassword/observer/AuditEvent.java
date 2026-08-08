package vaultpassword.observer;

import java.time.Instant;
import java.util.Objects;

public final class AuditEvent {
    private final AuditEventType type;
    private final String userId;
    private final String secretId;
    private final String detail;
    private final Instant occurredAt;

    public AuditEvent(AuditEventType type, String userId, String secretId, String detail) {
        this(type, userId, secretId, detail, Instant.now());
    }

    public AuditEvent(AuditEventType type, String userId, String secretId, String detail, Instant occurredAt) {
        this.type = Objects.requireNonNull(type, "type cannot be null");
        this.userId = Objects.requireNonNull(userId, "userId cannot be null");
        this.secretId = secretId == null ? "" : secretId;
        this.detail = detail == null ? "" : detail;
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt cannot be null");
    }

    public AuditEventType type() {
        return type;
    }

    public String userId() {
        return userId;
    }

    public String secretId() {
        return secretId;
    }

    public String detail() {
        return detail;
    }

    public Instant occurredAt() {
        return occurredAt;
    }
}
