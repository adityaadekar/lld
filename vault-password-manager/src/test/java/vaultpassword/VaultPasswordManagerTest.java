package vaultpassword;

import java.util.List;
import vaultpassword.crypto.AesGcmEncryptionStrategy;
import vaultpassword.crypto.XorEncryptionStrategy;
import vaultpassword.model.AutofillSuggestion;
import vaultpassword.model.Credential;
import vaultpassword.model.VaultSession;
import vaultpassword.service.VaultService;
import vaultpassword.util.DomainMatcher;

public final class VaultPasswordManagerTest {
    private VaultPasswordManagerTest() {
    }

    public static void main(String[] args) {
        authAndEncryptionAreSeparate();
        autofillMatchesByDomain();
        masterPasswordRotationReencryptsPasswordsOnly();
        encryptionStrategyMigrationPreservesPasswords();
        lockedSessionCannotAccessVault();
        System.out.println("All vault password manager tests passed.");
    }

    private static void authAndEncryptionAreSeparate() {
        VaultService vault = VaultService.createDefault();
        VaultSession session = vault.unlock("alice", "master123");

        vault.saveCredential(session, new Credential(
                "aws",
                "AWS Console",
                DomainMatcher.extractDomain("https://console.aws.amazon.com"),
                "https://console.aws.amazon.com",
                "alice@example.com",
                "secret-password"));

        Credential credential = vault.getCredential(session, "aws");
        if (!"secret-password".equals(credential.password())) {
            throw new AssertionError("Expected decrypted site password to match stored value");
        }
    }

    private static void autofillMatchesByDomain() {
        VaultService vault = VaultService.createDefault();
        VaultSession session = vault.unlock("alice", "master123");

        vault.saveCredential(session, new Credential(
                "github",
                "GitHub",
                "github.com",
                "https://github.com/login",
                "alice@example.com",
                "gh-password"));

        List<AutofillSuggestion> suggestions = vault.suggestForUrl(session, "https://www.github.com/session");
        if (suggestions.size() != 1) {
            throw new AssertionError("Expected one autofill suggestion for github.com");
        }
        if (!"gh-password".equals(suggestions.get(0).password())) {
            throw new AssertionError("Expected autofill suggestion to include decrypted password");
        }
    }

    private static void masterPasswordRotationReencryptsPasswordsOnly() {
        VaultService vault = VaultService.createDefault();
        VaultSession session = vault.unlock("alice", "master123");

        vault.saveCredential(session, new Credential(
                "db",
                "Database",
                "db.example.com",
                "https://db.example.com",
                "db-user",
                "db-password"));

        vault.rotateMasterPassword("alice", "master123", "master456");

        VaultSession newSession = vault.unlock("alice", "master456");
        Credential credential = vault.getCredential(newSession, "db");
        if (!"db-password".equals(credential.password())) {
            throw new AssertionError("Expected site password to remain unchanged after master key rotation");
        }

        try {
            vault.unlock("alice", "master123");
            throw new AssertionError("Expected old master password to stop working after rotation");
        } catch (IllegalStateException exception) {
            if (!exception.getMessage().contains("Invalid master password")) {
                throw new AssertionError("Unexpected error: " + exception.getMessage());
            }
        }
    }

    private static void encryptionStrategyMigrationPreservesPasswords() {
        VaultService vault = VaultService.createDefault();
        VaultSession session = vault.unlock("alice", "master123");

        vault.saveCredential(session, new Credential(
                "netflix",
                "Netflix",
                "netflix.com",
                "https://www.netflix.com/login",
                "alice@example.com",
                "netflix-pass"));

        if (!XorEncryptionStrategy.VERSION.equals(vault.systemEncryptionStrategy())) {
            throw new AssertionError("Expected default system strategy to be xor-v1");
        }

        vault.selectSystemEncryptionStrategy(AesGcmEncryptionStrategy.VERSION);
        int migratedCount = vault.migrateAllCredentialsToDefaultStrategy(session);

        if (migratedCount != 1) {
            throw new AssertionError("Expected one credential to migrate to aes-gcm-v1");
        }

        Credential credential = vault.getCredential(session, "netflix");
        if (!"netflix-pass".equals(credential.password())) {
            throw new AssertionError("Expected site password to remain unchanged after algorithm migration");
        }
    }

    private static void lockedSessionCannotAccessVault() {
        VaultService vault = VaultService.createDefault();
        VaultSession session = vault.unlock("alice", "master123");
        vault.lock(session);

        try {
            vault.getCredential(session, "missing");
            throw new AssertionError("Expected locked session to reject vault access");
        } catch (IllegalStateException exception) {
            if (!exception.getMessage().contains("Vault is locked")) {
                throw new AssertionError("Unexpected error: " + exception.getMessage());
            }
        }
    }
}
