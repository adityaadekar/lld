package vaultpassword.repository;

import java.util.Optional;
import vaultpassword.model.StoredSecret;

public interface SecretRepository {
    void save(StoredSecret secret);

    Optional<StoredSecret> findById(String id);
}
