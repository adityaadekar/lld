package vaultpassword.auth;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryUserAuthRepository implements UserAuthRepository {
    private final Map<String, UserAuthRecord> users = new ConcurrentHashMap<>();

    @Override
    public void save(UserAuthRecord record) {
        users.put(record.username(), record);
    }

    @Override
    public Optional<UserAuthRecord> findByUsername(String username) {
        return Optional.ofNullable(users.get(username));
    }
}
