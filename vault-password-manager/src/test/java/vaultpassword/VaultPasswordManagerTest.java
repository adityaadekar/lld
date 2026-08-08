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
        masterPasswordRotationReencryptsSecrets();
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

    private static void masterPasswordRotationReencryptsSecrets() {
        VaultService vault = VaultService.createDefault();
        vault.unlock("master123");
        vault.addSecret("aws", "AWS Key", "AKIA-DEMO");
        vault.addSecret("db", "Database", "db-password");

        vault.rotateMasterPassword("master123", "master456");

        Secret aws = vault.getSecret("aws");
        Secret db = vault.getSecret("db");
        if (!"AKIA-DEMO".equals(aws.value()) || !"db-password".equals(db.value())) {
            throw new AssertionError("Expected secrets to remain readable after key rotation");
        }

        try {
            vault.unlock("master123");
            throw new AssertionError("Expected old master password to stop working after rotation");
        } catch (IllegalStateException exception) {
            if (!exception.getMessage().contains("Invalid master password")) {
                throw new AssertionError("Unexpected error: " + exception.getMessage());
            }
        }

        vault.unlock("master456");
        Secret awsWithNewPassword = vault.getSecret("aws");
        if (!"AKIA-DEMO".equals(awsWithNewPassword.value())) {
            throw new AssertionError("Expected secrets to work with the new master password");
        }
    }
}
