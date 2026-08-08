package vaultpassword.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import vaultpassword.auth.AuthService;
import vaultpassword.auth.UserAuthRecord;
import vaultpassword.crypto.EncryptionStrategy;
import vaultpassword.crypto.VaultEncryptionPolicy;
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
    private final VaultEncryptionPolicy encryptionPolicy;
    private final VaultSessionStore sessionStore;

    VaultServiceImpl(
            AuthService authService,
            CredentialRepository repository,
            VaultKeyDeriver vaultKeyDeriver,
            VaultEncryptionPolicy encryptionPolicy,
            VaultSessionStore sessionStore) {
        this.authService = Objects.requireNonNull(authService, "authService cannot be null");
        this.repository = Objects.requireNonNull(repository, "repository cannot be null");
        this.vaultKeyDeriver = Objects.requireNonNull(vaultKeyDeriver, "vaultKeyDeriver cannot be null");
        this.encryptionPolicy = Objects.requireNonNull(encryptionPolicy, "encryptionPolicy cannot be null");
        this.sessionStore = Objects.requireNonNull(sessionStore, "sessionStore cannot be null");
    }

    @Override
    public VaultSession unlock(String username, String masterPassword) {
        UserAuthRecord authRecord = authService.authenticate(username, masterPassword);
        String vaultEncryptionKey = vaultKeyDeriver.deriveKey(masterPassword, authRecord.vaultSalt());
        return sessionStore.create(username, vaultEncryptionKey);
    }

    @Override
    public void lock(VaultSession session) {
        Objects.requireNonNull(session, "session cannot be null");
        sessionStore.invalidate(session.sessionToken());
    }

    @Override
    public void saveCredential(VaultSession session, Credential credential) {
        String vaultKey = requireVaultKey(session);
        repository.save(encryptCredential(
                credential,
                vaultKey,
                encryptionPolicy.defaultVersion()));
    }

    @Override
    public List<AutofillSuggestion> suggestForUrl(VaultSession session, String currentSiteUrl) {
        String vaultKey = requireVaultKey(session);
        String domain = DomainMatcher.extractDomain(currentSiteUrl);
        List<AutofillSuggestion> suggestions = new ArrayList<>();

        for (StoredCredential storedCredential : repository.findByDomain(domain)) {
            String password = decryptPassword(storedCredential, vaultKey);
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
        String vaultKey = requireVaultKey(session);
        StoredCredential storedCredential = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Credential not found: " + id));
        return toCredential(storedCredential, vaultKey);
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
            String plaintextPassword = decryptPassword(storedCredential, oldVaultKey);
            repository.save(encryptCredential(
                    toCredentialWithPlaintext(storedCredential, plaintextPassword),
                    newVaultKey,
                    storedCredential.encryptionVersion()));
        }

        authService.updatePasswordHash(username, newPassword);
        sessionStore.invalidateAllForUser(username);
    }

    @Override
    public void selectSystemEncryptionStrategy(String version) {
        encryptionPolicy.selectDefaultStrategy(version);
    }

    @Override
    public String systemEncryptionStrategy() {
        return encryptionPolicy.defaultVersion();
    }

    @Override
    public int migrateAllCredentialsToDefaultStrategy(VaultSession session) {
        String vaultKey = requireVaultKey(session);
        int migratedCount = 0;
        String targetVersion = encryptionPolicy.defaultVersion();

        for (StoredCredential storedCredential : repository.findAll()) {
            if (storedCredential.encryptionVersion().equals(targetVersion)) {
                continue;
            }

            String plaintextPassword = decryptPassword(storedCredential, vaultKey);
            repository.save(encryptCredential(
                    toCredentialWithPlaintext(storedCredential, plaintextPassword),
                    vaultKey,
                    targetVersion));
            migratedCount++;
        }
        return migratedCount;
    }

    private StoredCredential encryptCredential(Credential credential, String vaultKey, String encryptionVersion) {
        EncryptionStrategy strategy = encryptionPolicy.strategyFor(encryptionVersion);
        String encryptedPassword = strategy.encrypt(vaultKey, credential.password());
        return new StoredCredential(
                credential.id(),
                credential.title(),
                credential.domain(),
                credential.siteUrl(),
                credential.loginUsername(),
                encryptedPassword,
                encryptionVersion);
    }

    private String decryptPassword(StoredCredential storedCredential, String vaultKey) {
        return encryptionPolicy
                .strategyFor(storedCredential.encryptionVersion())
                .decrypt(vaultKey, storedCredential.encryptedPassword());
    }

    private Credential toCredential(StoredCredential storedCredential, String vaultKey) {
        return toCredentialWithPlaintext(storedCredential, decryptPassword(storedCredential, vaultKey));
    }

    private Credential toCredentialWithPlaintext(StoredCredential storedCredential, String plaintextPassword) {
        return new Credential(
                storedCredential.id(),
                storedCredential.title(),
                storedCredential.domain(),
                storedCredential.siteUrl(),
                storedCredential.loginUsername(),
                plaintextPassword);
    }

    private String requireVaultKey(VaultSession session) {
        Objects.requireNonNull(session, "session cannot be null");
        return sessionStore.requireVaultKey(session.sessionToken());
    }
}
