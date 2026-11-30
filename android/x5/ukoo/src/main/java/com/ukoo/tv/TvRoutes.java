package com.ukoo.tv;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Fixed public website routes; no private API or membership changes. */
final class TvRoutes {
    private TvRoutes() {}
    private static final String CATEGORY="https://www.youku.com/channel/webtv/list";
    private static final String[] LABELS={"电视剧","电影","综艺","动漫","少儿","纪录片"};
    private static String encode(String text) {
        // String overload is available on Android 9.
        try { return URLEncoder.encode(text,StandardCharsets.UTF_8.name()).replace("+","%20"); }
        catch (java.io.UnsupportedEncodingException impossible) { throw new AssertionError(impossible); }
    }
    static String category(int index) {
        if (index<0 || index>=LABELS.length) return null;
        return index==0 ? CATEGORY : CATEGORY+"?filter=type_"+encode(LABELS[index]);
    }
    static String search(String query) {
        if (query==null) return null;
        String value=query.trim();
        if (value.isEmpty() || value.length()>100) return null;
        return "https://so.youku.com/search_video/q_"+encode(value);
    }
    static boolean isAccountPage(String url) {
        if (!NavigationPolicy.allows(url)) return false;
        try {
            URI uri=new URI(url);
            String path=uri.getPath();
            return "www.youku.com".equalsIgnoreCase(uri.getHost())
                && ("/ku/usc/index".equals(path)||"/ku/usc/index/".equals(path));
        } catch (Exception invalid) { return false; }
    }
}
