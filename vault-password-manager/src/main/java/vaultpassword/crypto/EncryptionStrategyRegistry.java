package vaultpassword.crypto;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class EncryptionStrategyRegistry {
    private final Map<String, EncryptionStrategy> strategies = new LinkedHashMap<>();

    public EncryptionStrategyRegistry(Collection<EncryptionStrategy> strategies) {
        Objects.requireNonNull(strategies, "strategies cannot be null");
        for (EncryptionStrategy strategy : strategies) {
            register(strategy);
        }
    }

    public void register(EncryptionStrategy strategy) {
        Objects.requireNonNull(strategy, "strategy cannot be null");
        strategies.put(strategy.version(), strategy);
    }

    public EncryptionStrategy require(String version) {
        EncryptionStrategy strategy = strategies.get(version);
        if (strategy == null) {
            throw new IllegalArgumentException("Unsupported encryption version: " + version);
        }
        return strategy;
    }

    public boolean supports(String version) {
        return strategies.containsKey(version);
    }

    public Set<String> supportedVersions() {
        return Set.copyOf(strategies.keySet());
    }
}
