package vaultpassword.decorator;

import java.util.Objects;
import java.util.Optional;
import vaultpassword.auth.AuthenticationException;
import vaultpassword.model.AccessPolicy;
import vaultpassword.model.EncryptedSecret;
import vaultpassword.model.VaultSession;
import vaultpassword.repository.SecretRepository;

public final class AccessControlledSecretRepository implements SecretRepository {
    private final SecretRepository delegate;
    private final VaultSession session;

    public AccessControlledSecretRepository(SecretRepository delegate, VaultSession session) {
        this.delegate = Objects.requireNonNull(delegate, "delegate cannot be null");
        this.session = Objects.requireNonNull(session, "session cannot be null");
    }

    @Override
    public void save(EncryptedSecret secret) {
        requireWriteAccess();
        delegate.save(secret);
    }

    @Override
    public Optional<EncryptedSecret> findById(String secretId) {
        requireReadAccess();
        return delegate.findById(secretId);
    }

    @Override
    public boolean deleteById(String secretId) {
        requireWriteAccess();
        return delegate.deleteById(secretId);
    }

    private void requireReadAccess() {
        if (!session.accessPolicy().canRead()) {
            throw new AuthenticationException("Read access denied for user: " + session.userId());
        }
    }

    private void requireWriteAccess() {
        if (!session.accessPolicy().canWrite()) {
            throw new AuthenticationException("Write access denied for user: " + session.userId());
        }
    }
}
