package vaultpassword.repository;

import java.util.Collection;
import java.util.Optional;
import vaultpassword.model.StoredSecret;

public interface SecretRepository {
    void save(StoredSecret secret);

    Optional<StoredSecret> findById(String id);

    Collection<StoredSecret> findAll();
}
