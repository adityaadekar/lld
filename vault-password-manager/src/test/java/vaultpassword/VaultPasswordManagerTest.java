package vaultpassword;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import vaultpassword.auth.AuthenticationException;
import vaultpassword.auth.Credentials;
import vaultpassword.model.SecretEntries;
import vaultpassword.model.SecretEntry;
import vaultpassword.model.VaultSession;
import vaultpassword.service.VaultService;

public final class VaultPasswordManagerTest {
    private VaultPasswordManagerTest() {
    }

    public static void main(String[] args) {
        ownerCanStoreAndRetrieveSecret();
        secretRotationIncrementsVersion();
        viewerCanReadButCannotWrite();
        invalidPasswordIsRejected();
        System.out.println("All vault password manager tests passed.");
    }

    private static void ownerCanStoreAndRetrieveSecret() {
        VaultService vault = VaultService.createDefault();
        VaultSession session = vault.unlock(new Credentials("alice", "vault-master-password".toCharArray()));

        vault.storeSecret(session, SecretEntries.password("test-github", "GitHub", "secret-token"));

        SecretEntry retrieved = vault.retrieveSecret(session, "test-github");
        if (!"secret-token".equals(retrieved.plaintext())) {
            throw new AssertionError("Expected decrypted secret to match stored value");
        }
    }

    private static void secretRotationIncrementsVersion() {
        VaultService vault = VaultService.createDefault();
        VaultSession session = vault.unlock(new Credentials("alice", "vault-master-password".toCharArray()));

        vault.storeSecret(session, SecretEntries.password("test-db", "Database", "password-v1"));
        SecretEntry rotated = vault.rotateSecret(session, "test-db", "password-v2");

        if (rotated.metadata().version() != 2) {
            throw new AssertionError("Expected rotated secret version to be 2");
        }

        SecretEntry retrieved = vault.retrieveSecret(session, "test-db");
        if (!"password-v2".equals(retrieved.plaintext())) {
            throw new AssertionError("Expected rotated secret value to be password-v2");
        }
    }

    private static void viewerCanReadButCannotWrite() {
        VaultService vault = VaultService.createDefault();
        VaultSession ownerSession = vault.unlock(new Credentials("alice", "vault-master-password".toCharArray()));
        vault.storeSecret(ownerSession, SecretEntries.apiKey("test-aws", "AWS", "key-123"));

        VaultSession viewerSession = vault.unlock(new Credentials("bob", "vault-master-password".toCharArray()));
        SecretEntry retrieved = vault.retrieveSecret(viewerSession, "test-aws");
        if (!"key-123".equals(retrieved.plaintext())) {
            throw new AssertionError("Viewer should be able to read secrets");
        }

        try {
            vault.storeSecret(viewerSession, SecretEntries.secureNote("test-note", "Note", "blocked"));
            throw new AssertionError("Viewer should not be able to store secrets");
        } catch (AuthenticationException exception) {
            if (!exception.getMessage().contains("Write access denied")) {
                throw new AssertionError("Expected write access denial, got: " + exception.getMessage());
            }
        }
    }

    private static void invalidPasswordIsRejected() {
        VaultService vault = VaultService.createDefault();
        String output = captureOutput(() -> {
            try {
                vault.unlock(new Credentials("alice", "wrong-password".toCharArray()));
                throw new AssertionError("Expected invalid password to be rejected");
            } catch (AuthenticationException exception) {
                if (!exception.getMessage().contains("Invalid master password")) {
                    throw new AssertionError("Unexpected authentication error: " + exception.getMessage());
                }
            }
        });

        if (!output.contains("ACCESS_DENIED")) {
            throw new AssertionError("Expected audit log for access denial");
        }
    }

    private static String captureOutput(Runnable runnable) {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(output));
            runnable.run();
            return output.toString();
        } finally {
            System.setOut(originalOut);
        }
    }
}
