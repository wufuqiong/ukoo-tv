package com.ukoo.tv;

/** Pure policy for local playback bookmarks, not provider entitlement. */
final class ResumePolicy {
    private ResumePolicy(){}
    static String key(String url) {
        String safe=CatalogPolicy.video(url);
        if(safe==null||!safe.startsWith("https://v.youku.com/v_show/"))return null;
        int q=safe.indexOf('?');
        return q<0?safe:safe.substring(0,q);
    }
    static boolean valid(int position,int duration) {
        return duration>=180&&duration<=86400&&position>=10&&position<duration-20;
    }
    static boolean sameDuration(int a,int b){return a>=180&&b>=180&&Math.abs(a-b)<=3;}
    static String time(int seconds){
        int n=Math.max(0,seconds);
        return n>=3600?String.format(java.util.Locale.ROOT,"%d:%02d:%02d",n/3600,(n%3600)/60,n%60):
            String.format(java.util.Locale.ROOT,"%02d:%02d",n/60,n%60);
    }
}
