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
        Secret database = vault.getSecret("db");

        System.out.println("Retrieved " + github.name() + ": " + github.value());
        System.out.println("Retrieved " + database.name() + ": " + database.value());
    }
}
