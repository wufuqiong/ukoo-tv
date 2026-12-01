package com.ukoo.probe;

import java.net.URI;
import java.util.Locale;

/** Separate diagnostic APK, never evidence of production readiness. */
final class ProbePolicy {
    static final String HOME="https://www.youku.com/";
    static final String ACCOUNT="https://www.youku.com/ku/usc/index/";
    static final String SEARCH="https://so.youku.com/search_video/q_%E4%B8%89%E4%BD%93";
    private ProbePolicy(){}
    static boolean allows(String url){
        if(url==null)return false;
        try{
            URI u=new URI(url);
            if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getRawUserInfo()!=null
                ||(u.getPort()!=-1&&u.getPort()!=443))return false;
            String h=u.getHost().toLowerCase(Locale.ROOT);
            return h.equals("youku.com")||h.endsWith(".youku.com");
        }catch(Exception e){return false;}
    }
    static boolean verifiedX5(boolean callback,boolean extension,int core){
        return callback&&extension&&core>0;
    }
    static String engine(boolean requestedX5,boolean callback,boolean extension,int core){
        if(!requestedX5)return "SYSTEM";
        return verifiedX5(callback,extension,core)?"X5_CONFIRMED":"X5_NOT_CONFIRMED";
    }
}
