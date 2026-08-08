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

public final class RotateSecretCommand implements VaultCommand<SecretEntry> {
    private final SecretRepository repository;
    private final EncryptionStrategy encryptionStrategy;
    private final AuditPublisher auditPublisher;
    private final VaultSession session;
    private final String secretId;
    private final String newPlaintext;

    public RotateSecretCommand(
            SecretRepository repository,
            EncryptionStrategy encryptionStrategy,
            AuditPublisher auditPublisher,
            VaultSession session,
            String secretId,
            String newPlaintext) {
        this.repository = Objects.requireNonNull(repository, "repository cannot be null");
        this.encryptionStrategy = Objects.requireNonNull(encryptionStrategy, "encryptionStrategy cannot be null");
        this.auditPublisher = Objects.requireNonNull(auditPublisher, "auditPublisher cannot be null");
        this.session = Objects.requireNonNull(session, "session cannot be null");
        this.secretId = Objects.requireNonNull(secretId, "secretId cannot be null");
        this.newPlaintext = Objects.requireNonNull(newPlaintext, "newPlaintext cannot be null");
    }

    @Override
    public SecretEntry execute() {
        EncryptedSecret existingSecret = repository.findById(secretId)
                .orElseThrow(() -> new IllegalArgumentException("Secret not found: " + secretId));

        SecretEntry rotatedEntry = SecretEntry.of(
                existingSecret.metadata().nextVersion(),
                newPlaintext);

        EncryptionStrategy.EncryptedPayload payload = encryptionStrategy.encrypt(
                session.encryptionKey(),
                rotatedEntry.plaintext());

        repository.save(new EncryptedSecret(
                rotatedEntry.metadata(),
                payload.initializationVector(),
                payload.ciphertext()));

        auditPublisher.publish(new AuditEvent(
                AuditEventType.SECRET_ROTATED,
                session.userId(),
                secretId,
                "Rotated secret '" + existingSecret.metadata().name() + "' to version "
                        + rotatedEntry.metadata().version()));

        return rotatedEntry;
    }
}
