package com.ukoo.probe;

/** Same synthetic fixture in both APKs, no network or private content. */
final class ProbeFixture {
    private ProbeFixture(){}
    static final String HTML="<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width, initial-scale=1'>"
        +"<style>body{background:#121923;color:white;font:20px sans-serif;margin:16px}button{font:inherit;padding:12px}button:focus{outline:4px solid #80d8ff}#box{width:80%;aspect-ratio:16/9;max-height:200px;background:#284765;border:4px solid #80d8ff;display:flex;align-items:center;justify-content:center}</style></head>"
        +"<body><h2>Local engine fixture</h2><div id='box'>四边可见 / frame</div><button id='btn'>Focus + OK</button><p id='result'></p>"
        +"<script>var v=document.createElement('video');document.getElementById('result').textContent='JS OK | viewport '+innerWidth+'x'+innerHeight+' | H264 advertised: '+v.canPlayType('video/mp4; codecs=\"avc1.42E01E\"')+' | MSE: '+(typeof MediaSource!=='undefined')+' | EME API: '+(typeof navigator.requestMediaKeySystemAccess==='function');document.getElementById('btn').onclick=function(){this.textContent='OK event received';};</script></body></html>";
    // Only coarse booleans, viewport, video dimensions. No URLs, page text, identifiers or cookies leave JS.
    static final String INSPECT="(function(){try{var v=document.querySelectorAll('video'),w=0,h=0,n=0;for(var i=0;i<v.length;i++){var r=v[i].getBoundingClientRect();if(r.width>0&&r.height>0&&v[i].videoWidth>0){n++;w=v[i].videoWidth;h=v[i].videoHeight;}}return JSON.stringify({viewport:[innerWidth,innerHeight],visibleVideos:n,videoWidth:n===1?w:0,videoHeight:n===1?h:0,challenge:/请验证后继续|滑动验证|安全验证/.test((document.body&&document.body.innerText||'').slice(0,4000)),mse:typeof MediaSource!=='undefined',eme:typeof navigator.requestMediaKeySystemAccess==='function'});}catch(e){return '{}';}})()";
    static String sanitized(String raw){
        if(raw==null||raw.length()>2000)return "诊断不可用";
        try{
            Object decoded=new org.json.JSONTokener(raw).nextValue();if(!(decoded instanceof String))return "诊断不可用";
            org.json.JSONObject j=new org.json.JSONObject((String)decoded);
            org.json.JSONArray a=j.optJSONArray("viewport");
            if(a==null||a.length()!=2)return "诊断不可用";
            return "视口 "+a.optInt(0)+"×"+a.optInt(1)+"；可见视频 "+j.optInt("visibleVideos")
                +"；解码 "+j.optInt("videoWidth")+"×"+j.optInt("videoHeight")+"；验证提示 "+j.optBoolean("challenge")
                +"；MSE "+j.optBoolean("mse")+"；EME API "+j.optBoolean("eme");
        }catch(Exception e){return "诊断不可用";}
    }
}
