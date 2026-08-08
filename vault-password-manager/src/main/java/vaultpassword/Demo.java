package vaultpassword;

import vaultpassword.crypto.AesGcmEncryptionStrategy;
import vaultpassword.model.Credential;
import vaultpassword.model.VaultSession;
import vaultpassword.service.VaultService;
import vaultpassword.util.DomainMatcher;

public final class Demo {
    private Demo() {
    }

    public static void main(String[] args) {
        VaultService vault = VaultService.createDefault();
        VaultSession session = vault.unlock("alice", "master123");

        vault.saveCredential(session, new Credential(
                "cred-github",
                "GitHub",
                DomainMatcher.extractDomain("https://github.com/login"),
                "https://github.com/login",
                "alice@example.com",
                "github-password-123"));

        System.out.println("Saved with system strategy: " + vault.systemEncryptionStrategy());
        System.out.println("GitHub password: " + vault.getCredential(session, "cred-github").password());

        vault.selectSystemEncryptionStrategy(AesGcmEncryptionStrategy.VERSION);
        int migratedCount = vault.migrateAllCredentialsToDefaultStrategy(session);

        System.out.println("System upgraded default strategy to: " + vault.systemEncryptionStrategy());
        System.out.println("Migrated credentials: " + migratedCount);
        System.out.println("GitHub password after algorithm migration: "
                + vault.getCredential(session, "cred-github").password());
    }
}
