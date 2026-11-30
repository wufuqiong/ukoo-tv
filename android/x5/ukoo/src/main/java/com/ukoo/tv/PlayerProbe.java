package com.ukoo.tv;

import org.json.JSONObject;
import org.json.JSONTokener;

/** Local, read-only observation of the standard HTML media element. No account,
 * cookies, URLs, stream identifiers, license data or webpage content are read. */
final class PlayerProbe {
    private PlayerProbe() {}
    static final String SCRIPT = "(function(){try{var v=document.querySelector('video');"
        + "if(!v)return JSON.stringify({present:false});"
        + "return JSON.stringify({present:true,paused:!!v.paused,ended:!!v.ended,"
        + "muted:!!v.muted,width:v.videoWidth||0,height:v.videoHeight||0,"
        + "ready:v.readyState,network:v.networkState,error:v.error?v.error.code:0,"
        + "position:Number.isFinite(v.currentTime)?Math.floor(v.currentTime):0,"
        + "duration:Number.isFinite(v.duration)?Math.floor(v.duration):0,"
        + "volume:Math.round(v.volume*100)});}catch(e){return '{}';}})()";
    static String describe(String raw) {
        try {
            Object decoded = new JSONTokener(raw).nextValue();
            if (!(decoded instanceof String)) return "播放器：未获取到状态";
            JSONObject data=new JSONObject((String)decoded);
            if (!data.has("present")) return "播放器：状态不可用";
            if (!data.optBoolean("present")) return "播放器：未发现可见于当前页面的 HTML video（可能位于 iframe）";
            return "播放器："+(data.optBoolean("ended")?"已结束":data.optBoolean("paused")?"暂停":"播放中")
                +"\n视频尺寸："+data.optInt("width")+" × "+data.optInt("height")
                +"\n进度："+data.optInt("position")+" / "+data.optInt("duration")+" 秒"
                +"\n音量："+data.optInt("volume")+"%"+(data.optBoolean("muted")?"（静音）":"")
                +"\nreadyState："+data.optInt("ready")+" / networkState："+data.optInt("network")
                +"\n媒体错误码："+data.optInt("error")+"（0 表示未报告错误）";
        } catch (Exception invalid) { return "播放器：状态解析失败"; }
    }
}
