package com.ukoo.tv;

import org.json.JSONObject;
import org.json.JSONTokener;

/** Only unambiguous visible HTML media on the exact public player path. */
final class PlaybackState {
    final int position,duration;final boolean paused,ended;
    private PlaybackState(int position,int duration,boolean paused,boolean ended){
        this.position=position;this.duration=duration;this.paused=paused;this.ended=ended;
    }
    // Shared selection for read/seek, no source URL, license, account or iframe reads.
    static final String SELECT =
        "if(location.protocol!=='https:'||location.hostname!=='v.youku.com'||!/^\\/v_show\\/id_[A-Za-z0-9_=-]+\\.html$/.test(location.pathname))return 'unavailable';"
        +"var a=document.querySelectorAll('video'),v=null,n=0;"
        +"for(var i=0;i<a.length;i++){var r=a[i].getBoundingClientRect();"
        +"if(r.width>80&&r.height>60&&a[i].readyState>=2&&a[i].videoWidth>0){v=a[i];n++;}}"
        +"if(n!==1||!isFinite(v.duration)||!isFinite(v.currentTime)||v.error||v.duration<180||v.duration>86400)return 'unavailable';";
    static final String SCRIPT="(function(){try{"+SELECT
        +"return JSON.stringify({position:Math.floor(v.currentTime),duration:Math.floor(v.duration),paused:!!v.paused,ended:!!v.ended});"
        +"}catch(e){return 'unavailable';}})()";
    static PlaybackState parse(String raw){return parse(raw,180);}
    static PlaybackState parseBasic(String raw){return parse(raw,1);}
    private static PlaybackState parse(String raw,int minimumDuration){
        if(raw==null||raw.length()>1000)return null;
        try{
            Object decoded=new JSONTokener(raw).nextValue();if(!(decoded instanceof String))return null;
            JSONObject j=new JSONObject((String)decoded);
            int pos=j.getInt("position"),dur=j.getInt("duration");
            if(dur<minimumDuration||dur>86400||pos<0||pos>dur+1)return null;
            return new PlaybackState(pos,dur,j.getBoolean("paused"),j.getBoolean("ended"));
        }catch(Exception ignored){return null;}
    }
    static String resume(int position,int duration){
        if(!ResumePolicy.valid(position,duration))return null;
        return "(function(){try{"+SELECT
            +"if(Math.abs(v.duration-"+duration+")>3)return 'unavailable';"
            +"var target="+position+",ok=false;for(var i=0;i<v.seekable.length;i++){"
            +"if(target>=v.seekable.start(i)&&target<=v.seekable.end(i)){ok=true;break;}}"
            +"if(!ok)return 'unavailable';v.currentTime=target;return 'ok';}catch(e){return 'unavailable';}})()";
    }
}
