package vaultpassword.crypto;

import java.util.Objects;

public final class VaultEncryptionPolicy {
    private final EncryptionStrategyRegistry registry;
    private String defaultVersion;

    public VaultEncryptionPolicy(EncryptionStrategyRegistry registry, String defaultVersion) {
        this.registry = Objects.requireNonNull(registry, "registry cannot be null");
        this.defaultVersion = requireSupportedVersion(defaultVersion);
    }

    public String defaultVersion() {
        return defaultVersion;
    }

    public void selectDefaultStrategy(String version) {
        defaultVersion = requireSupportedVersion(version);
    }

    public EncryptionStrategy defaultStrategy() {
        return registry.require(defaultVersion);
    }

    public EncryptionStrategy strategyFor(String version) {
        return registry.require(version);
    }

    private String requireSupportedVersion(String version) {
        return registry.require(version).version();
    }
}
