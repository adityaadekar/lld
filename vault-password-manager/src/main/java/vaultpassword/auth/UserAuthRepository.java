package vaultpassword.auth;

import java.util.Optional;

public interface UserAuthRepository {
    void save(UserAuthRecord record);

    Optional<UserAuthRecord> findByUsername(String username);
}
