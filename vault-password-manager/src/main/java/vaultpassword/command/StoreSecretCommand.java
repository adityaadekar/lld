package vaultpassword.command;

import java.util.Objects;
import vaultpassword.crypto.EncryptionStrategy;
import vaultpassword.model.EncryptedSecret;
import vaultpassword.model.SecretEntry;
import vaultpassword.model.VaultSession;
import vaultpassword.observer.AuditEvent;
import vaultpassword.observer.AuditEventType;
import vaultpassword.observer.AuditPublisher;
import vaultpassword.repository.SecretRepository;

public final class StoreSecretCommand implements VaultCommand<SecretEntry> {
    private final SecretRepository repository;
    private final EncryptionStrategy encryptionStrategy;
    private final AuditPublisher auditPublisher;
    private final VaultSession session;
    private final SecretEntry secretEntry;

    public StoreSecretCommand(
            SecretRepository repository,
            EncryptionStrategy encryptionStrategy,
            AuditPublisher auditPublisher,
            VaultSession session,
            SecretEntry secretEntry) {
        this.repository = Objects.requireNonNull(repository, "repository cannot be null");
        this.encryptionStrategy = Objects.requireNonNull(encryptionStrategy, "encryptionStrategy cannot be null");
        this.auditPublisher = Objects.requireNonNull(auditPublisher, "auditPublisher cannot be null");
        this.session = Objects.requireNonNull(session, "session cannot be null");
        this.secretEntry = Objects.requireNonNull(secretEntry, "secretEntry cannot be null");
    }

    @Override
    public SecretEntry execute() {
        EncryptionStrategy.EncryptedPayload payload = encryptionStrategy.encrypt(
                session.encryptionKey(),
                secretEntry.plaintext());
        EncryptedSecret encryptedSecret = new EncryptedSecret(
                secretEntry.metadata(),
                payload.initializationVector(),
                payload.ciphertext());
        repository.save(encryptedSecret);
        auditPublisher.publish(new AuditEvent(
                AuditEventType.SECRET_STORED,
                session.userId(),
                secretEntry.metadata().secretId(),
                "Stored secret '" + secretEntry.metadata().name() + "' version "
                        + secretEntry.metadata().version()));
        return secretEntry;
    }
}
