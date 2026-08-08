package vaultpassword.service;

import java.util.List;
import vaultpassword.auth.AuthService;
import vaultpassword.auth.DefaultAuthService;
import vaultpassword.auth.InMemoryUserAuthRepository;
import vaultpassword.crypto.AesGcmEncryptionStrategy;
import vaultpassword.crypto.EncryptionStrategyRegistry;
import vaultpassword.crypto.Pbkdf2VaultKeyDeriver;
import vaultpassword.crypto.VaultEncryptionPolicy;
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
        CredentialRepository credentialRepository = new InMemoryCredentialRepository();
        VaultKeyDeriver vaultKeyDeriver = new Pbkdf2VaultKeyDeriver();
        EncryptionStrategyRegistry strategyRegistry = new EncryptionStrategyRegistry(List.of(
                new XorEncryptionStrategy(),
                new AesGcmEncryptionStrategy()));
        VaultEncryptionPolicy encryptionPolicy = new VaultEncryptionPolicy(
                strategyRegistry,
                XorEncryptionStrategy.VERSION);

        VaultService vaultService = new VaultServiceImpl(
                authService,
                credentialRepository,
                vaultKeyDeriver,
                encryptionPolicy,
                new InMemoryVaultSessionStore());

        authService.register("alice", "master123");
        return vaultService;
    }

    VaultSession unlock(String username, String masterPassword);

    void lock(VaultSession session);

    void saveCredential(VaultSession session, Credential credential);

    List<AutofillSuggestion> suggestForUrl(VaultSession session, String currentSiteUrl);

    Credential getCredential(VaultSession session, String id);

    void rotateMasterPassword(String username, String oldPassword, String newPassword);

    void selectSystemEncryptionStrategy(String version);

    String systemEncryptionStrategy();

    int migrateAllCredentialsToDefaultStrategy(VaultSession session);
}
