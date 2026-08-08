package vaultpassword;

import vaultpassword.model.Secret;
import vaultpassword.service.VaultService;

public final class Demo {
    private Demo() {
    }

    public static void main(String[] args) {
        VaultService vault = VaultService.createDefault();

        vault.unlock("master123");
        vault.addSecret("github", "GitHub", "ghp_demo_token");
        vault.addSecret("db", "Production DB", "db-password-42");

        Secret github = vault.getSecret("github");
        System.out.println("Before rotation: " + github.name() + " = " + github.value());

        vault.rotateMasterPassword("master123", "master456");
        System.out.println("Master password rotated. Customer secrets stay the same.");

        Secret githubAfterRotation = vault.getSecret("github");
        Secret databaseAfterRotation = vault.getSecret("db");
        System.out.println("After rotation: " + githubAfterRotation.name() + " = " + githubAfterRotation.value());
        System.out.println("After rotation: " + databaseAfterRotation.name() + " = " + databaseAfterRotation.value());
    }
}
