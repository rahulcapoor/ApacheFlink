package com.fedex.etl.config;

import java.util.Objects;

/**
 * Forward-looking Azure Key Vault provider.
 *
 * <p>Key Vault resolution is intentionally NOT implemented yet. This class is a
 * fully working decorator: today it delegates every lookup to a fallback
 * {@link ConfigProvider} (typically {@link EnvConfigProvider}). When Key Vault
 * integration is added, only {@link #resolveSecret(String)} needs to be
 * implemented — no caller has to change, because everyone depends on the
 * {@link ConfigProvider} abstraction.
 *
 * <p>Design contract for the future implementation:
 * <ul>
 *   <li>Secret-backed keys (e.g. connection strings, passwords) resolve from the
 *       vault first.</li>
 *   <li>Non-secret keys continue to resolve from the {@code fallback}.</li>
 * </ul>
 */
public final class KeyVaultConfigProvider implements ConfigProvider {

    private final ConfigProvider fallback;

    public KeyVaultConfigProvider(ConfigProvider fallback) {
        this.fallback = Objects.requireNonNull(fallback, "fallback");
    }

    @Override
    public String get(String key) {
        String secret = resolveSecret(key);
        return secret != null ? secret : fallback.get(key);
    }

    /**
     * Hook for future Azure Key Vault resolution. Returns {@code null} today so
     * that every key transparently falls back to the delegate provider.
     */
    private String resolveSecret(String key) {
        return null;
    }
}
