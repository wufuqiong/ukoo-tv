package com.ukoo.tv;

/** Fixed user-initiated actions on the authorized site's HTML media element. */
final class PlayerControls {
    private PlayerControls(){}
    static String script(int action){
        String operation;
        switch(action){
            case 0:operation="if(v.paused){var p=v.play();if(p&&p.catch)p.catch(function(){});}else v.pause();";break;
            case 1:operation="if(!isFinite(v.duration))return 'unavailable';v.currentTime=Math.max(0,v.currentTime-10);";break;
            case 2:operation="if(!isFinite(v.duration))return 'unavailable';v.currentTime=Math.min(v.duration,v.currentTime+10);";break;
            default:return null;
        }
        return "(function(){try{if(location.protocol!=='https:'||location.hostname!=='v.youku.com')return 'unavailable';"
            +"var v=document.querySelector('video');if(!v||v.readyState<1)return 'unavailable';"+operation
            +"return 'ok';}catch(e){return 'unavailable';}})()";
    }
}
