package vaultpassword.repository;

import java.util.Optional;
import vaultpassword.model.EncryptedSecret;

public interface SecretRepository {
    void save(EncryptedSecret secret);

    Optional<EncryptedSecret> findById(String secretId);

    boolean deleteById(String secretId);
}
