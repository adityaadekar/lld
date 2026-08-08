package vaultpassword.command;

public interface VaultCommand<T> {
    T execute();
}
