package vaultpassword.repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import vaultpassword.model.EncryptedSecret;

public final class InMemorySecretRepository implements SecretRepository {
    private final Map<String, EncryptedSecret> secrets = new ConcurrentHashMap<>();

    @Override
    public void save(EncryptedSecret secret) {
        secrets.put(secret.metadata().secretId(), secret);
    }

    @Override
    public Optional<EncryptedSecret> findById(String secretId) {
        return Optional.ofNullable(secrets.get(secretId));
    }

    @Override
    public boolean deleteById(String secretId) {
        return secrets.remove(secretId) != null;
    }
}
