package vaultpassword;

import vaultpassword.model.Secret;
import vaultpassword.service.VaultService;

public final class VaultPasswordManagerTest {
    private VaultPasswordManagerTest() {
    }

    public static void main(String[] args) {
        storeAndRetrieveSecret();
        lockedVaultBlocksAccess();
        wrongPasswordFailsUnlock();
        System.out.println("All vault password manager tests passed.");
    }

    private static void storeAndRetrieveSecret() {
        VaultService vault = VaultService.createDefault();
        vault.unlock("master123");
        vault.addSecret("aws", "AWS Key", "AKIA-DEMO");

        Secret secret = vault.getSecret("aws");
        if (!"AKIA-DEMO".equals(secret.value())) {
            throw new AssertionError("Expected decrypted secret to match stored value");
        }
    }

    private static void lockedVaultBlocksAccess() {
        VaultService vault = VaultService.createDefault();
        try {
            vault.addSecret("x", "X", "value");
            throw new AssertionError("Expected locked vault to reject addSecret");
        } catch (IllegalStateException exception) {
            if (!exception.getMessage().contains("Vault is locked")) {
                throw new AssertionError("Unexpected error: " + exception.getMessage());
            }
        }
    }

    private static void wrongPasswordFailsUnlock() {
        VaultService vault = VaultService.createDefault();
        try {
            vault.unlock("wrong-password");
            throw new AssertionError("Expected wrong password to fail unlock");
        } catch (IllegalStateException exception) {
            if (!exception.getMessage().contains("Invalid master password")) {
                throw new AssertionError("Unexpected error: " + exception.getMessage());
            }
        }
    }
}
