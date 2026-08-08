package vaultpassword.service;

import vaultpassword.crypto.EncryptionStrategy;
import vaultpassword.crypto.XorEncryptionStrategy;
import vaultpassword.model.Secret;
import vaultpassword.repository.InMemorySecretRepository;
import vaultpassword.repository.SecretRepository;

public interface VaultService {
    static VaultService createDefault() {
        return new VaultServiceImpl(
                "master123",
                new InMemorySecretRepository(),
                new XorEncryptionStrategy());
    }

    void unlock(String masterPassword);

    void rotateMasterPassword(String oldPassword, String newPassword);

    void addSecret(String id, String name, String value);

    Secret getSecret(String id);
}
