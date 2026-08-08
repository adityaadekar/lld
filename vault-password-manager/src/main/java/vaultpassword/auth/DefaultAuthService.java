package vaultpassword.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;

public final class DefaultAuthService implements AuthService {
    private final UserAuthRepository repository;
    private final SecureRandom secureRandom = new SecureRandom();

    public DefaultAuthService(UserAuthRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository cannot be null");
    }

    @Override
    public UserAuthRecord authenticate(String username, String masterPassword) {
        UserAuthRecord record = repository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Unknown user: " + username));

        if (!record.passwordHash().equals(hashPassword(masterPassword, record.authSalt()))) {
            throw new IllegalStateException("Invalid master password");
        }
        return record;
    }

    @Override
    public UserAuthRecord register(String username, String masterPassword) {
        if (repository.findByUsername(username).isPresent()) {
            throw new IllegalStateException("User already exists: " + username);
        }

        byte[] authSalt = randomSalt();
        byte[] vaultSalt = randomSalt();
        UserAuthRecord record = new UserAuthRecord(
                username,
                hashPassword(masterPassword, authSalt),
                authSalt,
                vaultSalt);
        repository.save(record);
        return record;
    }

    @Override
    public void updatePasswordHash(String username, String masterPassword) {
        UserAuthRecord existing = repository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Unknown user: " + username));
        repository.save(new UserAuthRecord(
                existing.username(),
                hashPassword(masterPassword, existing.authSalt()),
                existing.authSalt(),
                existing.vaultSalt()));
    }

    private byte[] randomSalt() {
        byte[] salt = new byte[16];
        secureRandom.nextBytes(salt);
        return salt;
    }

    static String hashPassword(String masterPassword, byte[] salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt);
            digest.update(masterPassword.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest.digest());
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to hash master password", exception);
        }
    }
}
