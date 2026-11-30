package com.ukoo.tv;

import java.net.URI;
import java.util.Locale;

/** Top-level navigation policy; no device/entitlement spoofing. */
public final class NavigationPolicy {
    public static final String HOME = "https://www.youku.com/";
    public static final String ACCOUNT = "https://www.youku.com/ku/usc/index/";
    private NavigationPolicy() {}

    public static boolean allowsPlayerPage(String value) {
        if (!allows(value)) return false;
        try {
            return "v.youku.com".equalsIgnoreCase(new URI(value).getHost());
        } catch (Exception invalid) { return false; }
    }

    public static boolean allowsProtectedMedia(String page,String origin,String[] resources) {
        if (!allowsPlayerPage(page) || !allowsPlayerPage(origin) || resources == null || resources.length != 1) return false;
        return "android.webkit.resource.PROTECTED_MEDIA_ID".equals(resources[0]);
    }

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
