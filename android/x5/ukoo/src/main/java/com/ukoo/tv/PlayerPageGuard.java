package com.ukoo.tv;

/** Bind a command to the exact canonical player path at JS execution time. */
final class PlayerPageGuard {
    private PlayerPageGuard(){}
    static String bind(String url,String script){
        String key=ResumePolicy.key(url);
        if(key==null||script==null)return null;
        // Canonical path contains only the allowlisted ASCII video ID grammar.
        String path=key.substring("https://v.youku.com".length());
        return "(function(){if(location.protocol!=='https:'||location.hostname!=='v.youku.com'||(location.port&&location.port!=='443')||location.pathname!=='"
            +path+"')return 'unavailable';return "+script+";})()";
    }
}
