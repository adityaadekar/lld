package vaultpassword.service;

import java.util.Map;
import java.util.Objects;
import vaultpassword.auth.AuthenticationException;
import vaultpassword.auth.Authenticator;
import vaultpassword.auth.Credentials;
import vaultpassword.auth.MasterPasswordAuthenticator;
import vaultpassword.command.RetrieveSecretCommand;
import vaultpassword.command.RotateSecretCommand;
import vaultpassword.command.StoreSecretCommand;
import vaultpassword.crypto.AesGcmEncryptionStrategy;
import vaultpassword.crypto.EncryptionStrategy;
import vaultpassword.crypto.KeyDerivationStrategy;
import vaultpassword.crypto.Pbkdf2KeyDerivationStrategy;
import vaultpassword.decorator.AccessControlledSecretRepository;
import vaultpassword.model.AccessPolicy;
import vaultpassword.model.SecretEntry;
import vaultpassword.model.VaultSession;
import vaultpassword.observer.AuditEvent;
import vaultpassword.observer.AuditEventType;
import vaultpassword.observer.AuditPublisher;
import vaultpassword.observer.ConsoleAuditListener;
import vaultpassword.repository.InMemorySecretRepository;
import vaultpassword.repository.SecretRepository;

final class DefaultVaultService implements VaultService {
    private final Authenticator authenticator;
    private final SecretRepository secretRepository;
    private final EncryptionStrategy encryptionStrategy;
    private final AuditPublisher auditPublisher;

    DefaultVaultService(
            Authenticator authenticator,
            SecretRepository secretRepository,
            EncryptionStrategy encryptionStrategy,
            AuditPublisher auditPublisher) {
        this.authenticator = Objects.requireNonNull(authenticator, "authenticator cannot be null");
        this.secretRepository = Objects.requireNonNull(secretRepository, "secretRepository cannot be null");
        this.encryptionStrategy = Objects.requireNonNull(encryptionStrategy, "encryptionStrategy cannot be null");
        this.auditPublisher = Objects.requireNonNull(auditPublisher, "auditPublisher cannot be null");
    }

    static VaultService createDefault() {
        KeyDerivationStrategy keyDerivationStrategy = Pbkdf2KeyDerivationStrategy.withDefaultSalt();
        Authenticator authenticator = new MasterPasswordAuthenticator(
                keyDerivationStrategy,
                Map.of(
                        "alice", AccessPolicy.OWNER,
                        "bob", AccessPolicy.VIEWER),
                "vault-master-password".toCharArray());

        AuditPublisher auditPublisher = new AuditPublisher();
        auditPublisher.register(new ConsoleAuditListener());

        return new DefaultVaultService(
                authenticator,
                new InMemorySecretRepository(),
                new AesGcmEncryptionStrategy(),
                auditPublisher);
    }

    @Override
    public VaultSession unlock(Credentials credentials) {
        try {
            VaultSession session = authenticator.authenticate(credentials);
            auditPublisher.publish(new AuditEvent(
                    AuditEventType.VAULT_UNLOCKED,
                    session.userId(),
                    "",
                    "Vault unlocked with policy " + session.accessPolicy()));
            return session;
        } catch (AuthenticationException exception) {
            auditPublisher.publish(new AuditEvent(
                    AuditEventType.ACCESS_DENIED,
                    credentials.userId(),
                    "",
                    exception.getMessage()));
            throw exception;
        }
    }

    @Override
    public SecretEntry storeSecret(VaultSession session, SecretEntry secretEntry) {
        return new StoreSecretCommand(
                accessControlledRepository(session),
                encryptionStrategy,
                auditPublisher,
                session,
                secretEntry).execute();
    }

    @Override
    public SecretEntry retrieveSecret(VaultSession session, String secretId) {
        return new RetrieveSecretCommand(
                accessControlledRepository(session),
                encryptionStrategy,
                auditPublisher,
                session,
                secretId).execute();
    }

    @Override
    public SecretEntry rotateSecret(VaultSession session, String secretId, String newPlaintext) {
        return new RotateSecretCommand(
                accessControlledRepository(session),
                encryptionStrategy,
                auditPublisher,
                session,
                secretId,
                newPlaintext).execute();
    }

    @Override
    public boolean deleteSecret(VaultSession session, String secretId) {
        if (!session.accessPolicy().canWrite()) {
            AuthenticationException exception = new AuthenticationException(
                    "Write access denied for user: " + session.userId());
            auditPublisher.publish(new AuditEvent(
                    AuditEventType.ACCESS_DENIED,
                    session.userId(),
                    secretId,
                    exception.getMessage()));
            throw exception;
        }

        boolean deleted = secretRepository.deleteById(secretId);
        if (deleted) {
            auditPublisher.publish(new AuditEvent(
                    AuditEventType.SECRET_DELETED,
                    session.userId(),
                    secretId,
                    "Deleted secret " + secretId));
        }
        return deleted;
    }

    private SecretRepository accessControlledRepository(VaultSession session) {
        return new AccessControlledSecretRepository(secretRepository, session);
    }
}
