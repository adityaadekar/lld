package vaultpassword.service;

import vaultpassword.auth.Credentials;
import vaultpassword.model.SecretEntry;
import vaultpassword.model.VaultSession;

public interface VaultService {
    static VaultService createDefault() {
        return DefaultVaultService.createDefault();
    }

    VaultSession unlock(Credentials credentials);

    SecretEntry storeSecret(VaultSession session, SecretEntry secretEntry);

    SecretEntry retrieveSecret(VaultSession session, String secretId);

    SecretEntry rotateSecret(VaultSession session, String secretId, String newPlaintext);

    boolean deleteSecret(VaultSession session, String secretId);
}
