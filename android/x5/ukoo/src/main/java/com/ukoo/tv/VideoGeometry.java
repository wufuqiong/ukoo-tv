package com.ukoo.tv;

import org.json.JSONObject;
import org.json.JSONTokener;

/** Read only top-level visible media geometry; never inspect frames, sources or authorization.
 * The optional fit action changes only the selected video's display box, not decoding or rights.
 */
final class VideoGeometry {
    private VideoGeometry(){}
    private static final String SELECT=
        "if(location.protocol!=='https:'||!(location.hostname==='youku.com'||/\\.youku\\.com$/.test(location.hostname))||(location.port&&location.port!=='443'))return '{}';"
        +"if(/请验证后继续|滑动验证|安全验证/.test((document.body&&document.body.innerText||'').slice(0,4000)))return JSON.stringify({challenge:true});"
        +"var a=document.querySelectorAll('video'),v=null,n=0;"
        +"for(var i=0;i<a.length;i++){var e=a[i],r=e.getBoundingClientRect(),s=getComputedStyle(e);"
        +"if(r.width>40&&r.height>30&&e.videoWidth>0&&e.videoHeight>0&&s.visibility!=='hidden'&&s.display!=='none'){v=e;n++;}}";
    private static final String SNAPSHOT=
        "var w=document.documentElement.clientWidth||window.innerWidth,h=document.documentElement.clientHeight||window.innerHeight;"
        +"if(n!==1)return JSON.stringify({count:n,viewportWidth:w,viewportHeight:h});"
        +"var r=v.getBoundingClientRect();return JSON.stringify({count:n,viewportWidth:w,viewportHeight:h,"
        +"width:v.videoWidth,height:v.videoHeight,boxWidth:Math.round(r.width),boxHeight:Math.round(r.height),"
        +"left:Math.round(r.left),top:Math.round(r.top),fit:getComputedStyle(v).objectFit||'',paused:!!v.paused,"
        +"ready:v.readyState,network:v.networkState,error:v.error?v.error.code:0});";
    static final String READ="(function(){try{"+SELECT+SNAPSHOT+"}catch(e){return '{}';}})()";
    static String fit(String host,String path,int webWidth,int webHeight){
        return fit(host,path,webWidth,webHeight,false);
    }
    static String fit(String host,String path,int webWidth,int webHeight,boolean automatic){
        if(host==null||path==null||(automatic&&(webWidth<=0||webHeight<=0)))return null;
        // Match the user-selected page at execution; do not include query or fragment.
        return "(function(){try{if(location.hostname!=="+JSONObject.quote(host)+"||location.pathname!=="+JSONObject.quote(path)+")return '{}';"
            +SELECT+"if(n!==1||v.error||v.readyState<2)return '{}';"
            +(automatic?"if(v.paused||v.ended)return '{}';":"")
            +"var w=document.documentElement.clientWidth||window.innerWidth,h=document.documentElement.clientHeight||window.innerHeight;"
            // A mobile page may report a CSS viewport taller than the visible WebView.
            +(webWidth>0&&webHeight>0?"h=Math.min(h,Math.floor(w*"+webHeight+"/"+webWidth+"));":"")
            +"for(var p=v.parentElement;p&&p!==document.body;p=p.parentElement){var s=getComputedStyle(p),r=p.getBoundingClientRect();"
            +"if(r.width>0&&/hidden|clip|scroll|auto/.test(s.overflowX))w=Math.min(w,r.width);"
            +"if(r.height>0&&/hidden|clip|scroll|auto/.test(s.overflowY))h=Math.min(h,r.height);}"
            +"if(w<40||h<30)return '{}';var k=Math.min(w/v.videoWidth,h/v.videoHeight);"
            +(automatic?"var current=v.getBoundingClientRect();if(current.width<=w+1&&current.height<=h+1&&current.top>=-1&&current.bottom<=h+1&&current.left>=-1&&current.right<=w+1)return JSON.stringify({count:1,width:v.videoWidth,height:v.videoHeight,alreadyFits:true});":"")
            +"if(!v.__ukooDisplayBefore){var keys=['object-fit','width','height','max-width','max-height'],old=[];for(var i=0;i<keys.length;i++)old.push([keys[i],v.style.getPropertyValue(keys[i]),v.style.getPropertyPriority(keys[i])]);v.__ukooDisplayBefore=old;v.__ukooScrollBefore=[window.pageXOffset||0,window.pageYOffset||0];}"
            +"v.style.setProperty('object-fit','contain','important');"
            +"v.style.setProperty('width',Math.floor(v.videoWidth*k)+'px','important');"
            +"v.style.setProperty('height',Math.floor(v.videoHeight*k)+'px','important');"
            +"v.style.setProperty('max-width','100%','important');v.style.setProperty('max-height','100%','important');"
            +"try{v.scrollIntoView({block:'center',inline:'center'});}catch(e){v.scrollIntoView(false);}"
            +SNAPSHOT+"}catch(e){return '{}';}})()";
    }
    static String restore(String host,String path){
        return "(function(){try{if(location.hostname!=="+JSONObject.quote(host)+"||location.pathname!=="+JSONObject.quote(path)+")return 'unavailable';"
            +"if(location.protocol!=='https:'||!(location.hostname==='youku.com'||/\\.youku\\.com$/.test(location.hostname))||(location.port&&location.port!=='443'))return 'unavailable';"
            +"var a=document.querySelectorAll('video');for(var i=0;i<a.length;i++){var v=a[i],old=v.__ukooDisplayBefore;if(!old)continue;for(var j=0;j<old.length;j++){if(old[j][1])v.style.setProperty(old[j][0],old[j][1],old[j][2]);else v.style.removeProperty(old[j][0]);}delete v.__ukooDisplayBefore;var pos=v.__ukooScrollBefore;delete v.__ukooScrollBefore;if(pos)window.scrollTo(pos[0],pos[1]);}return 'ok';}catch(e){return 'unavailable';}})()";
    }
    static JSONObject parse(String raw){
        if(raw==null||raw.length()>2000)return null;
        try{Object decoded=new JSONTokener(raw).nextValue();return decoded instanceof String?new JSONObject((String)decoded):null;}
        catch(Exception e){return null;}
    }
    static int[] dimensions(JSONObject o){
        if(o==null||o.optInt("count")!=1)return null;
        int w=o.optInt("width"),h=o.optInt("height");
        return w>0&&h>0&&w<=16384&&h<=16384?new int[]{w,h}:null;
    }
    static String describe(JSONObject o){
        if(o==null||!o.has("count"))return "视频布局：未获得状态";
        String viewport="网页视口："+o.optInt("viewportWidth")+" × "+o.optInt("viewportHeight")+" CSS px";
        if(dimensions(o)==null)return viewport+"\n可识别视频："+o.optInt("count")+"（未取得唯一视频尺寸；可能在独立播放器或 iframe）";
        return viewport+"\n解码视频："+o.optInt("width")+" × "+o.optInt("height")
            +"\n视频显示框："+o.optInt("boxWidth")+" × "+o.optInt("boxHeight")+" CSS px"
            +"\n显示位置："+o.optInt("left")+", "+o.optInt("top")+"；适配："+o.optString("fit","未知")
            +"\nreadyState："+o.optInt("ready")+" / networkState："+o.optInt("network")+" / 媒体错误："+o.optInt("error");
    }
}
