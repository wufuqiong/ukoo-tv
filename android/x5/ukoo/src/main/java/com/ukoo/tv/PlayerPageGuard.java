package com.ukoo.tv;

/** Bind a command to the exact canonical player path at JS execution time. */
final class PlayerPageGuard {
    private PlayerPageGuard(){}
    static boolean owns(String selected,String actual){
        String actualKey=ResumePolicy.key(actual);
        if(actualKey==null)return false;
        if(actualKey.equals(ResumePolicy.key(selected)))return true;
        String a=series(selected),b=series(actual);
        return a!=null&&a.equals(b);
    }
    private static String series(String url){
        String safe=CatalogPolicy.video(url);
        if(safe==null)return null;
        int q=safe.indexOf("?s=");return q<0?null:safe.substring(q+3);
    }
    static String bind(String url,String script){
        String key=ResumePolicy.key(url);
        if(key==null||script==null)return null;
        // Canonical path contains only the allowlisted ASCII video ID grammar.
        String path=key.substring("https://v.youku.com".length());
        return "(function(){if(location.protocol!=='https:'||location.hostname!=='v.youku.com'||(location.port&&location.port!=='443')||location.pathname!=='"
            +path+"')return 'unavailable';return "+script+";})()";
    }
}
