package vaultpassword.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import vaultpassword.model.StoredCredential;

public interface CredentialRepository {
    void save(StoredCredential credential);

    Optional<StoredCredential> findById(String id);

    Collection<StoredCredential> findAll();

    List<StoredCredential> findByDomain(String domain);
}
