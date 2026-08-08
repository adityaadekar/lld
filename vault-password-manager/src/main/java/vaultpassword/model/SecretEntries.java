package vaultpassword.model;

public final class SecretEntries {
    private SecretEntries() {
    }

    public static SecretEntry password(String secretId, String name, String password) {
        return SecretEntry.builder(secretId, name)
                .category("password")
                .plaintext(password)
                .build();
    }

    public static SecretEntry apiKey(String secretId, String name, String apiKey) {
        return SecretEntry.builder(secretId, name)
                .category("api-key")
                .plaintext(apiKey)
                .build();
    }

    public static SecretEntry secureNote(String secretId, String name, String note) {
        return SecretEntry.builder(secretId, name)
                .category("note")
                .plaintext(note)
                .build();
    }
}
