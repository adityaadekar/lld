package vaultpassword;

import vaultpassword.auth.Credentials;
import vaultpassword.model.SecretEntries;
import vaultpassword.model.SecretEntry;
import vaultpassword.model.VaultSession;
import vaultpassword.service.VaultService;

public final class Demo {
    private Demo() {
    }

    public static void main(String[] args) {
        VaultService vault = VaultService.createDefault();

        VaultSession ownerSession = vault.unlock(new Credentials("alice", "vault-master-password".toCharArray()));
        printSeparator();

        storeAndRetrieveSecrets(vault, ownerSession);
        printSeparator();

        rotateDatabasePassword(vault, ownerSession);
        printSeparator();

        demonstrateViewerRestrictions(vault);
    }

    private static void storeAndRetrieveSecrets(VaultService vault, VaultSession session) {
        SecretEntry githubPassword = vault.storeSecret(
                session,
                SecretEntries.password("sec-github", "GitHub", "ghp_demo_token_123"));

        SecretEntry awsKey = vault.storeSecret(
                session,
                SecretEntries.apiKey("sec-aws", "AWS Production", "AKIA-DEMO-KEY"));

        System.out.println("Stored: " + githubPassword.metadata().name());
        System.out.println("Stored: " + awsKey.metadata().name());

        SecretEntry retrievedGithub = vault.retrieveSecret(session, "sec-github");
        System.out.println("Retrieved GitHub secret version " + retrievedGithub.metadata().version());
    }

    private static void rotateDatabasePassword(VaultService vault, VaultSession session) {
        vault.storeSecret(
                session,
                SecretEntries.password("sec-db", "Production Database", "old-db-password"));

        SecretEntry rotated = vault.rotateSecret(session, "sec-db", "new-db-password-v2");
        System.out.println("Rotated database secret to version " + rotated.metadata().version());

        SecretEntry retrieved = vault.retrieveSecret(session, "sec-db");
        System.out.println("Current database password: " + retrieved.plaintext());
    }

    private static void demonstrateViewerRestrictions(VaultService vault) {
        VaultSession viewerSession = vault.unlock(new Credentials("bob", "vault-master-password".toCharArray()));

        SecretEntry note = vault.retrieveSecret(viewerSession, "sec-github");
        System.out.println("Viewer read allowed for: " + note.metadata().name());

        try {
            vault.storeSecret(
                    viewerSession,
                    SecretEntries.secureNote("sec-note", "Private note", "Should fail"));
        } catch (RuntimeException exception) {
            System.out.println("Viewer write blocked: " + exception.getMessage());
        }
    }

    private static void printSeparator() {
        System.out.println();
        System.out.println("-----");
        System.out.println();
    }
}
