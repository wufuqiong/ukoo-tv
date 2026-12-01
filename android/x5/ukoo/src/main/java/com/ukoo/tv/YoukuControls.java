package com.ukoo.tv;

import java.net.URI;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import java.util.ArrayList;
import java.util.List;

/** Local, user-triggered official Youku controls, based on utao's Youku detail
 * adapter (GPL-3.0). No script downloads, private player APIs, entitlement edits,
 * account reads or challenge actions. The page itself performs every action.
 */
final class YoukuControls {
    private YoukuControls(){}
    static boolean playerHost(String url){return NavigationPolicy.allowsPlayerPage(url);}
    static String bind(String url,String action){
        if(!playerHost(url)||action==null)return null;
        try{
            URI uri=new URI(url);
            return "(function(){try{if(location.protocol!=='https:'||location.hostname!=='v.youku.com'||(location.port&&location.port!=='443')||location.pathname!=="
                +JSONObject.quote(uri.getRawPath())+")return 'unavailable';"
                +"function shown(e){if(!e||e.disabled||e.getAttribute('aria-disabled')==='true')return false;var r=e.getBoundingClientRect(),s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                +"function clickOne(selector){var a=document.querySelectorAll(selector),e=null,n=0;for(var i=0;i<a.length;i++){if(shown(a[i])){e=a[i];n++;}}if(n!==1)return false;e.click();return true;}"
                +"function label(e){return (e.innerText||e.textContent||'').replace(/\\s+/g,' ').trim();}"
                +action+"}catch(e){return 'unavailable';}})()";
        }catch(Exception e){return null;}
    }
    static final String PLAY="return clickOne('.kui-play-icon-0')?'ok':'unavailable';";
    static final String WEB_FULL="return clickOne('#webfullscreen-icon')?'ok':'unavailable';";
    static final String FULL="return clickOne('#fullscreen-icon')?'ok':'unavailable';";
    static final String OPEN_QUALITY="return clickOne('[com=quality]')?'ok':'unavailable';";
    static final String QUALITY_LIST=
        "var a=document.querySelectorAll('.kui-quality-quality-item'),out=[];"
        +"for(var i=0;i<a.length&&i<30;i++){if(!shown(a[i]))continue;var t=label(a[i]);"
        +"if(t&&t.length<=50)out.push(t);}return JSON.stringify(out);";
    static String quality(String label){
        if(label==null||label.isEmpty()||label.length()>50)return null;
        return "var a=document.querySelectorAll('.kui-quality-quality-item'),e=null,n=0,t="+JSONObject.quote(label)+";"
            +"for(var i=0;i<a.length&&i<30;i++){if(shown(a[i])&&label(a[i])===t){e=a[i];n++;}}"
            +"if(n!==1)return 'unavailable';e.click();return 'ok';";
    }
    static List<String> labels(String raw){
        List<String> out=new ArrayList<>();
        if(raw==null||raw.length()>5000)return out;
        try{Object decoded=new JSONTokener(raw).nextValue();if(!(decoded instanceof String))return out;
            JSONArray a=new JSONArray((String)decoded);
            for(int i=0;i<Math.min(a.length(),30);i++){String s=a.optString(i,"");
                if(!s.isEmpty()&&s.length()<=50&&!out.contains(s))out.add(s);}
        }catch(Exception ignored){}
        return out;
    }
    static boolean ok(String raw){return "\"ok\"".equals(raw);}
}
