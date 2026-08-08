package vaultpassword;

import java.util.List;
import vaultpassword.model.AutofillSuggestion;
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

        vault.saveCredential(session, new Credential(
                "cred-netflix",
                "Netflix",
                DomainMatcher.extractDomain("https://www.netflix.com/login"),
                "https://www.netflix.com/login",
                "alice@example.com",
                "netflix-password-456"));

        List<AutofillSuggestion> githubSuggestions =
                vault.suggestForUrl(session, "https://github.com/login");
        System.out.println("Autofill on github.com:");
        for (AutofillSuggestion suggestion : githubSuggestions) {
            System.out.println("  " + suggestion.title() + " / " + suggestion.loginUsername());
        }

        vault.rotateMasterPassword("alice", "master123", "master456");
        VaultSession newSession = vault.unlock("alice", "master456");

        List<AutofillSuggestion> afterRotation =
                vault.suggestForUrl(newSession, "https://github.com/login");
        System.out.println("After master password rotation:");
        System.out.println("  " + afterRotation.get(0).title() + " / " + afterRotation.get(0).loginUsername());
    }
}
