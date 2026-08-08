package vaultpassword.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import vaultpassword.auth.AuthService;
import vaultpassword.auth.UserAuthRecord;
import vaultpassword.crypto.EncryptionStrategy;
import vaultpassword.crypto.VaultKeyDeriver;
import vaultpassword.model.AutofillSuggestion;
import vaultpassword.model.Credential;
import vaultpassword.model.StoredCredential;
import vaultpassword.model.VaultSession;
import vaultpassword.repository.CredentialRepository;
import vaultpassword.util.DomainMatcher;

final class VaultServiceImpl implements VaultService {
    private final AuthService authService;
    private final CredentialRepository repository;
    private final VaultKeyDeriver vaultKeyDeriver;
    private final EncryptionStrategy encryptionStrategy;

    VaultServiceImpl(
            AuthService authService,
            CredentialRepository repository,
            VaultKeyDeriver vaultKeyDeriver,
            EncryptionStrategy encryptionStrategy) {
        this.authService = Objects.requireNonNull(authService, "authService cannot be null");
        this.repository = Objects.requireNonNull(repository, "repository cannot be null");
        this.vaultKeyDeriver = Objects.requireNonNull(vaultKeyDeriver, "vaultKeyDeriver cannot be null");
        this.encryptionStrategy = Objects.requireNonNull(encryptionStrategy, "encryptionStrategy cannot be null");
    }

    @Override
    public VaultSession unlock(String username, String masterPassword) {
        UserAuthRecord authRecord = authService.authenticate(username, masterPassword);
        String vaultEncryptionKey = vaultKeyDeriver.deriveKey(masterPassword, authRecord.vaultSalt());
        return new VaultSession(username, vaultEncryptionKey);
    }

    @Override
    public void saveCredential(VaultSession session, Credential credential) {
        requireUnlocked(session);
        String encryptedPassword = encryptionStrategy.encrypt(session.vaultEncryptionKey(), credential.password());
        repository.save(new StoredCredential(
                credential.id(),
                credential.title(),
                credential.domain(),
                credential.siteUrl(),
                credential.loginUsername(),
                encryptedPassword));
    }

    @Override
    public List<AutofillSuggestion> suggestForUrl(VaultSession session, String currentSiteUrl) {
        requireUnlocked(session);
        String domain = DomainMatcher.extractDomain(currentSiteUrl);
        List<AutofillSuggestion> suggestions = new ArrayList<>();

        for (StoredCredential storedCredential : repository.findByDomain(domain)) {
            String password = encryptionStrategy.decrypt(
                    session.vaultEncryptionKey(),
                    storedCredential.encryptedPassword());
            suggestions.add(new AutofillSuggestion(
                    storedCredential.id(),
                    storedCredential.title(),
                    storedCredential.loginUsername(),
                    password));
        }
        return suggestions;
    }

    @Override
    public Credential getCredential(VaultSession session, String id) {
        requireUnlocked(session);
        StoredCredential storedCredential = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Credential not found: " + id));
        String password = encryptionStrategy.decrypt(
                session.vaultEncryptionKey(),
                storedCredential.encryptedPassword());
        return new Credential(
                storedCredential.id(),
                storedCredential.title(),
                storedCredential.domain(),
                storedCredential.siteUrl(),
                storedCredential.loginUsername(),
                password);
    }

    @Override
    public void rotateMasterPassword(String username, String oldPassword, String newPassword) {
        Objects.requireNonNull(oldPassword, "oldPassword cannot be null");
        Objects.requireNonNull(newPassword, "newPassword cannot be null");

        if (oldPassword.equals(newPassword)) {
            throw new IllegalArgumentException("New master password must differ from the old password");
        }

        UserAuthRecord authRecord = authService.authenticate(username, oldPassword);
        String oldVaultKey = vaultKeyDeriver.deriveKey(oldPassword, authRecord.vaultSalt());
        String newVaultKey = vaultKeyDeriver.deriveKey(newPassword, authRecord.vaultSalt());

        for (StoredCredential storedCredential : repository.findAll()) {
            String plaintextPassword = encryptionStrategy.decrypt(oldVaultKey, storedCredential.encryptedPassword());
            String reencryptedPassword = encryptionStrategy.encrypt(newVaultKey, plaintextPassword);
            repository.save(new StoredCredential(
                    storedCredential.id(),
                    storedCredential.title(),
                    storedCredential.domain(),
                    storedCredential.siteUrl(),
                    storedCredential.loginUsername(),
                    reencryptedPassword));
        }

        authService.updatePasswordHash(username, newPassword);
    }

    private void requireUnlocked(VaultSession session) {
        Objects.requireNonNull(session, "session cannot be null");
        if (session.vaultEncryptionKey() == null || session.vaultEncryptionKey().isBlank()) {
            throw new IllegalStateException("Vault is locked. Call unlock() first.");
        }
    }
}
