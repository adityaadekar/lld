package vaultpassword.service;

import java.util.Objects;
import vaultpassword.crypto.EncryptionStrategy;
import vaultpassword.model.Secret;
import vaultpassword.model.StoredSecret;
import vaultpassword.repository.SecretRepository;

final class VaultServiceImpl implements VaultService {
    private String currentMasterPassword;
    private final SecretRepository repository;
    private final EncryptionStrategy encryptionStrategy;
    private String encryptionKey;

    VaultServiceImpl(
            String expectedMasterPassword,
            SecretRepository repository,
            EncryptionStrategy encryptionStrategy) {
        this.currentMasterPassword = Objects.requireNonNull(expectedMasterPassword, "expectedMasterPassword cannot be null");
        this.repository = Objects.requireNonNull(repository, "repository cannot be null");
        this.encryptionStrategy = Objects.requireNonNull(encryptionStrategy, "encryptionStrategy cannot be null");
    }

    @Override
    public void unlock(String masterPassword) {
        requireValidMasterPassword(masterPassword);
        this.encryptionKey = masterPassword;
    }

    @Override
    public void rotateMasterPassword(String oldPassword, String newPassword) {
        Objects.requireNonNull(oldPassword, "oldPassword cannot be null");
        Objects.requireNonNull(newPassword, "newPassword cannot be null");
        requireValidMasterPassword(oldPassword);

        if (oldPassword.equals(newPassword)) {
            throw new IllegalArgumentException("New master password must differ from the old password");
        }

        for (StoredSecret storedSecret : repository.findAll()) {
            String plaintext = encryptionStrategy.decrypt(oldPassword, storedSecret.encryptedValue());
            String reencryptedValue = encryptionStrategy.encrypt(newPassword, plaintext);
            repository.save(new StoredSecret(storedSecret.id(), storedSecret.name(), reencryptedValue));
        }

        currentMasterPassword = newPassword;
        if (encryptionKey != null) {
            encryptionKey = newPassword;
        }
    }

    @Override
    public void addSecret(String id, String name, String value) {
        requireUnlocked();
        String encryptedValue = encryptionStrategy.encrypt(encryptionKey, value);
        repository.save(new StoredSecret(id, name, encryptedValue));
    }

    @Override
    public Secret getSecret(String id) {
        requireUnlocked();
        StoredSecret storedSecret = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Secret not found: " + id));
        String value = encryptionStrategy.decrypt(encryptionKey, storedSecret.encryptedValue());
        return new Secret(storedSecret.id(), storedSecret.name(), value);
    }

    private void requireValidMasterPassword(String masterPassword) {
        if (!currentMasterPassword.equals(masterPassword)) {
            throw new IllegalStateException("Invalid master password");
        }
    }

    private void requireUnlocked() {
        if (encryptionKey == null) {
            throw new IllegalStateException("Vault is locked. Call unlock() first.");
        }
    }
}
