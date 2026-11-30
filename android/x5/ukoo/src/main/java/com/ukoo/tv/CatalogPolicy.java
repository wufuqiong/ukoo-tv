package com.ukoo.tv;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Anonymous public metadata only; playback links are canonicalized before use or persistence. */
final class CatalogPolicy {
    static final String[] CATEGORIES={"电视剧","电影","综艺","动漫","少儿","纪录片"};
    private CatalogPolicy() {}
    private static String encode(String value) {
        try { return URLEncoder.encode(value,StandardCharsets.UTF_8.name()); }
        catch(java.io.UnsupportedEncodingException impossible){ throw new AssertionError(impossible); }
    }
    static String endpoint(int category,int page) {
        if(category<0||category>=CATEGORIES.length||page<1||page>20) return null;
        return "https://www.youku.com/category/data?session="
            +encode("{\"scene\":\"search_component_paging\",\"id\":227939}")
            +"&params="+encode("{\"type\":\""+CATEGORIES[category]+"\",\"sort\":7}")+"&pageNo="+page;
    }
    private static URI secure(String value) {
        if(value==null||value.length()>2048) return null;
        try {
            URI u=new URI(value.startsWith("//")?"https:"+value:value);
            if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getRawUserInfo()!=null
                ||(u.getPort()!=-1&&u.getPort()!=443)) return null;
            return u;
        } catch(Exception ignored){ return null; }
    }
    static String video(String value) {
        URI u=secure(value);
        if(u==null||!"v.youku.com".equalsIgnoreCase(u.getHost())) return null;
        String p=u.getRawPath();
        if(p==null||!p.matches("/(?:v_show|v_nextstage)/id_[A-Za-z0-9_=-]{1,150}\\.html")) return null;
        // Retain only a public series identifier, never arbitrary query/session data.
        String result="https://v.youku.com"+p;
        String q=u.getRawQuery();
        if(q!=null) for(String part:q.split("&")) {
            if(part.matches("s=[A-Za-z0-9_=-]{1,150}")) return result+"?"+part;
        }
        return result;
    }
    static String image(String value) {
        URI u=secure(value);
        if(u==null) return null;
        String h=u.getHost().toLowerCase(Locale.ROOT);
        if(!within(h,"youku.com")&&!within(h,"ykimg.com")&&!within(h,"alicdn.com")) return null;
        // Public poster URL; reject userinfo, non-TLS, unusual port, fragment, and any query string.
        return "https://"+h+(u.getRawPath()==null?"":u.getRawPath());
    }
    private static boolean within(String host,String domain){return host.equals(domain)||host.endsWith("."+domain);}
}
