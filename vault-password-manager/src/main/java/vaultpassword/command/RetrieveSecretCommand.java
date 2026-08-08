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

public final class RetrieveSecretCommand implements VaultCommand<SecretEntry> {
    private final SecretRepository repository;
    private final EncryptionStrategy encryptionStrategy;
    private final AuditPublisher auditPublisher;
    private final VaultSession session;
    private final String secretId;

    public RetrieveSecretCommand(
            SecretRepository repository,
            EncryptionStrategy encryptionStrategy,
            AuditPublisher auditPublisher,
            VaultSession session,
            String secretId) {
        this.repository = Objects.requireNonNull(repository, "repository cannot be null");
        this.encryptionStrategy = Objects.requireNonNull(encryptionStrategy, "encryptionStrategy cannot be null");
        this.auditPublisher = Objects.requireNonNull(auditPublisher, "auditPublisher cannot be null");
        this.session = Objects.requireNonNull(session, "session cannot be null");
        this.secretId = Objects.requireNonNull(secretId, "secretId cannot be null");
    }

    @Override
    public SecretEntry execute() {
        EncryptedSecret encryptedSecret = repository.findById(secretId)
                .orElseThrow(() -> new IllegalArgumentException("Secret not found: " + secretId));

        String plaintext = encryptionStrategy.decrypt(
                session.encryptionKey(),
                new EncryptionStrategy.EncryptedPayload(
                        encryptedSecret.initializationVector(),
                        encryptedSecret.ciphertext()));

        auditPublisher.publish(new AuditEvent(
                AuditEventType.SECRET_RETRIEVED,
                session.userId(),
                secretId,
                "Retrieved secret '" + encryptedSecret.metadata().name() + "' version "
                        + encryptedSecret.metadata().version()));

        return SecretEntry.of(encryptedSecret.metadata(), plaintext);
    }
}
