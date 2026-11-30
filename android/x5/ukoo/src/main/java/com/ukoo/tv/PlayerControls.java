package com.ukoo.tv;

/** Fixed remote actions only on an unambiguous official video and within seekable ranges. */
final class PlayerControls {
    private PlayerControls(){}
    static String rate(int index){
        String value=PlaybackRate.value(index);
        if(value==null)return null;
        return "(function(){try{"+PlaybackState.SELECT+"v.playbackRate="+value+";return Math.abs(v.playbackRate-"+value+")<0.01?'ok':'unavailable';}catch(e){return 'unavailable';}})()";
    }
    static String script(int action){
        String operation;
        switch(action){
            case 0:operation="if(v.paused){var p=v.play();if(p&&p.catch)p.catch(function(){});}else v.pause();";break;
            case 1:operation="var target=Math.max(0,v.currentTime-10);";break;
            case 2:operation="var target=Math.min(v.duration,v.currentTime+10);";break;
            default:return null;
        }
        String seek=action==0?"":"var ok=false;for(var i=0;i<v.seekable.length;i++){if(target>=v.seekable.start(i)&&target<=v.seekable.end(i)){ok=true;break;}}if(!ok)return 'unavailable';v.currentTime=target;";
        return "(function(){try{"+PlaybackState.SELECT+operation+seek+"return 'ok';}catch(e){return 'unavailable';}})()";
    }
}
