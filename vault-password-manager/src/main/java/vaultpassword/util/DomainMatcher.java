package vaultpassword.util;

import java.net.URI;

public final class DomainMatcher {
    private DomainMatcher() {
    }

    public static String extractDomain(String siteUrl) {
        URI uri = URI.create(siteUrl.startsWith("http") ? siteUrl : "https://" + siteUrl);
        String host = uri.getHost();
        if (host == null) {
            throw new IllegalArgumentException("Invalid site URL: " + siteUrl);
        }
        return host.startsWith("www.") ? host.substring(4) : host;
    }

    public static boolean matches(String storedDomain, String currentSiteUrl) {
        return extractDomain(currentSiteUrl).equalsIgnoreCase(storedDomain);
    }
}
