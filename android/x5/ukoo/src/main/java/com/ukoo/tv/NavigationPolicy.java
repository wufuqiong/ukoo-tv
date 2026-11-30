package com.ukoo.tv;

import java.net.URI;
import java.util.Locale;

/** Top-level navigation policy; no device/entitlement spoofing. */
public final class NavigationPolicy {
    public static final String HOME = "https://www.youku.com/";
    private NavigationPolicy() {}

    public static boolean allows(String value) {
        if (value == null) return false;
        try {
            URI uri = new URI(value);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getRawUserInfo() != null
                    || uri.getHost() == null || (uri.getPort() != -1 && uri.getPort() != 443)) {
                return false;
            }
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            return host.equals("youku.com") || host.endsWith(".youku.com");
        } catch (Exception invalid) {
            return false;
        }
    }
}
