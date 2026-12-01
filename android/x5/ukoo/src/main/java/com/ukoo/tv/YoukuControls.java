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
    static boolean playerHost(String url){return NavigationPolicy.allows(url);}
    static String bind(String url,String action){
        if(!playerHost(url)||action==null)return null;
        try{
            URI uri=new URI(url);
            return "(function(){try{if(location.protocol!=='https:'||location.hostname!=="+JSONObject.quote(uri.getHost().toLowerCase(java.util.Locale.ROOT))+"||(location.port&&location.port!=='443')||location.pathname!=="
                +JSONObject.quote(uri.getRawPath())+")return 'unavailable';"
                +"if(/请验证后继续|滑动验证|安全验证/.test((document.body&&document.body.innerText||'').slice(0,4000)))return 'unavailable';"
                +"function shown(e){if(!e||e.disabled||e.getAttribute('aria-disabled')==='true')return false;var r=e.getBoundingClientRect(),s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
                +"function clickOne(selector){var a=document.querySelectorAll(selector),e=null,n=0;for(var i=0;i<a.length;i++){if(shown(a[i])){e=a[i];n++;}}if(n!==1)return false;e.click();return true;}"
                +"function label(e){return (e.innerText||e.textContent||'').replace(/\\s+/g,' ').trim();}"
                +action+"}catch(e){return 'unavailable';}})()";
        }catch(Exception e){return null;}
    }
    // Basic controls do not require a long episode or a recognized episode URL.
    // Resume/auto-next retain their separate, stricter identity and duration checks.
    private static final String MEDIA=
        "var a=document.querySelectorAll('video'),v=null,n=0;for(var i=0;i<a.length;i++){var r=a[i].getBoundingClientRect(),s=getComputedStyle(a[i]);"
        +"if(r.width>40&&r.height>30&&a[i].readyState>=2&&a[i].videoWidth>0&&s.visibility!=='hidden'&&s.display!=='none'){v=a[i];n++;}}"
        +"if(n!==1||v.error)return 'unavailable';";
    static final String PLAY=MEDIA
        +"if(clickOne('.kui-play-icon-0'))return 'ok';"
        +"if(v.paused){var p=v.play();if(p&&p.catch)p.catch(function(){});return 'requested';}v.pause();return 'ok';";
    static final String STATUS=MEDIA
        +"if(!isFinite(v.duration)||!isFinite(v.currentTime)||v.duration<1||v.duration>86400)return 'unavailable';"
        +"return JSON.stringify({position:Math.floor(v.currentTime),duration:Math.floor(v.duration),paused:!!v.paused,ended:!!v.ended});";
    static String seek(int delta){
        if(delta!=-10&&delta!=10)return null;
        return MEDIA+"if(!isFinite(v.duration)||!isFinite(v.currentTime))return 'unavailable';var target=Math.max(0,Math.min(v.duration,v.currentTime+"+delta+")),ok=false;"
            +"for(var i=0;i<v.seekable.length;i++){if(target>=v.seekable.start(i)&&target<=v.seekable.end(i)){ok=true;break;}}"
            +"if(!ok)return 'unavailable';v.currentTime=target;return 'ok';";
    }
    static String speed(int index){
        String rate=PlaybackRate.value(index);if(rate==null)return null;
        return MEDIA+"v.playbackRate="+rate+";return Math.abs(v.playbackRate-"+rate+")<0.01?'ok':'unavailable';";
    }
    static final String LOGIN=
        "if(/请验证后继续|滑动验证|安全验证/.test((document.body&&document.body.innerText||'').slice(0,4000)))return 'unavailable';"
        +"var box=document.getElementById('alibaba-login-box');if(shown(box))return 'ok';"
        +"var a=document.querySelectorAll('[data-spm=usercenter] img,.crmusercenter_avatar img'),e=null,n=0;"
        +"for(var i=0;i<a.length;i++){var t=a[i].getAttribute('title')||a[i].getAttribute('alt')||'';"
        +"if(shown(a[i])&&/^(登录|点击登录|立即登录|扫码登录)$/.test(t)){e=a[i];n++;}}"
        +"if(n!==1)return 'unavailable';e.click();return 'ok';";
    static final String WEB_FULL=MEDIA+"return clickOne('#webfullscreen-icon')?'ok':'unavailable';";
    static final String FULL=MEDIA+"return clickOne('#fullscreen-icon')?'ok':'unavailable';";
    static final String OPEN_QUALITY=MEDIA+"return clickOne('[com=quality]')?'ok':'unavailable';";
    static final String QUALITY_LIST=MEDIA+
        "var a=document.querySelectorAll('.kui-quality-quality-item'),out=[];"
        +"for(var i=0;i<a.length&&i<30;i++){if(!shown(a[i]))continue;var t=label(a[i]);"
        +"if(t&&t.length<=50)out.push(t);}return JSON.stringify(out);";
    static String quality(String label){
        if(label==null||label.isEmpty()||label.length()>50)return null;
        return MEDIA+"var a=document.querySelectorAll('.kui-quality-quality-item'),e=null,n=0,t="+JSONObject.quote(label)+";"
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
    static boolean ok(String raw){return "\"ok\"".equals(raw)||"\"requested\"".equals(raw);}
}
