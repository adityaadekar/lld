package vaultpassword.service;

import java.util.List;
import vaultpassword.auth.AuthService;
import vaultpassword.auth.DefaultAuthService;
import vaultpassword.auth.InMemoryUserAuthRepository;
import vaultpassword.crypto.EncryptionStrategy;
import vaultpassword.crypto.Pbkdf2VaultKeyDeriver;
import vaultpassword.crypto.VaultKeyDeriver;
import vaultpassword.crypto.XorEncryptionStrategy;
import vaultpassword.model.AutofillSuggestion;
import vaultpassword.model.Credential;
import vaultpassword.model.VaultSession;
import vaultpassword.repository.CredentialRepository;
import vaultpassword.repository.InMemoryCredentialRepository;

public interface VaultService {
    static VaultService createDefault() {
        InMemoryUserAuthRepository authRepository = new InMemoryUserAuthRepository();
        AuthService authService = new DefaultAuthService(authRepository);
        VaultService vaultService = new VaultServiceImpl(
                authService,
                new InMemoryCredentialRepository(),
                new Pbkdf2VaultKeyDeriver(),
                new XorEncryptionStrategy());

        authService.register("alice", "master123");
        return vaultService;
    }

    VaultSession unlock(String username, String masterPassword);

    void saveCredential(VaultSession session, Credential credential);

    List<AutofillSuggestion> suggestForUrl(VaultSession session, String currentSiteUrl);

    Credential getCredential(VaultSession session, String id);

    void rotateMasterPassword(String username, String oldPassword, String newPassword);
}
