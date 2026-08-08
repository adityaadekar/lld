package vaultpassword.repository;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import vaultpassword.model.StoredSecret;

public final class InMemorySecretRepository implements SecretRepository {
    private final Map<String, StoredSecret> secrets = new ConcurrentHashMap<>();

    @Override
    public void save(StoredSecret secret) {
        secrets.put(secret.id(), secret);
    }

    @Override
    public Optional<StoredSecret> findById(String id) {
        return Optional.ofNullable(secrets.get(id));
    }

    @Override
    public Collection<StoredSecret> findAll() {
        return secrets.values();
    }
}
