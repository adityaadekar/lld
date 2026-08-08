package vaultpassword.repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import vaultpassword.model.StoredCredential;

public final class InMemoryCredentialRepository implements CredentialRepository {
    private final Map<String, StoredCredential> credentials = new ConcurrentHashMap<>();

    @Override
    public void save(StoredCredential credential) {
        credentials.put(credential.id(), credential);
    }

    @Override
    public Optional<StoredCredential> findById(String id) {
        return Optional.ofNullable(credentials.get(id));
    }

    @Override
    public Collection<StoredCredential> findAll() {
        return credentials.values();
    }

    @Override
    public List<StoredCredential> findByDomain(String domain) {
        List<StoredCredential> matches = new ArrayList<>();
        for (StoredCredential credential : credentials.values()) {
            if (credential.domain().equalsIgnoreCase(domain)) {
                matches.add(credential);
            }
        }
        return matches;
    }
}
