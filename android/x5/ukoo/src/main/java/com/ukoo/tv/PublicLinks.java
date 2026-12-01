package com.ukoo.tv;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

/** Reads visible public navigation links only, on explicit search/episode actions.
 * Never reads media source, session data, iframe contents, or account information.
 * The official page remains usable if the structure is unsupported.
 */
final class PublicLinks {
    private PublicLinks(){}
    private static final String COMMON=
        "function visible(e){var r=e.getBoundingClientRect();var s=getComputedStyle(e);"
        +"return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';}"
        +"function text(e){return (e.textContent||'').replace(/\\s+/g,' ').trim();}"
        +"function publicVideo(e){var m=/^https:\\/\\/v\\.youku\\.com(\\/(?:v_show|v_nextstage)\\/id_[A-Za-z0-9_=-]{1,150}\\.html)(?:[?#]|$)/.exec(e.href||'');"
        +"if(!m)return '';var s=/[?&]s=([A-Za-z0-9_=-]{1,150})(?:[&#]|$)/.exec((e.search||''));return 'https://v.youku.com'+m[1]+(s?'?s='+s[1]:'');}"
        +"function publicImage(im){var m=/^https:\\/\\/[^/?#]+\\/[^?#]*/.exec(im.currentSrc||im.src||'');return m?m[0]:'';}"
        +"var a=document.querySelectorAll('a[href]'),out=[],seen={};";
    private static final String CARDS=
        COMMON
        +"var body=document.body;if(!body)return '[]';var visibleText=(body.innerText||'').slice(0,4000);"
        +"if(/请验证后继续|滑动验证|安全验证/.test(visibleText))return '[]';"
        +"for(var i=0;i<a.length&&i<2500&&out.length<60;i++){var e=a[i],href=publicVideo(e);"
        +"if(href.indexOf('https://v.youku.com/v_show/id_')!==0&&href.indexOf('https://v.youku.com/v_nextstage/id_')!==0)continue;"
        +"if(seen[href]||!visible(e))continue;var im=e.querySelector('img');"
        +"var name=e.getAttribute('title')||(im&&im.getAttribute('alt'))||text(e);"
        +"name=(name||'').replace(/\\s+/g,' ').trim();"
        +"if(!name||name.length>100||/^(播放|立即播放|观看|详情|更多|预告|VIP|会员)$/i.test(name))continue;seen[href]=1;"
        +"out.push({title:name,videoLink:href,img:im?publicImage(im):'',summary:''});}"
        +"return JSON.stringify(out);";
    static final String SEARCH="(function(){try{"
        +"if(location.protocol!=='https:'||location.hostname!=='so.youku.com'||location.pathname.indexOf('/search_video/')!==0)return '[]';"
        +CARDS+"}catch(e){return '[]';}})()";
    static final String BROWSE="(function(){try{"
        +"if(location.protocol!=='https:'||(location.port&&location.port!=='443'))return '[]';"
        +"var host=location.hostname,path=location.pathname;"
        +"var listing=(host==='www.youku.com'&&(path==='/'||path==='/ku/webhome'||path==='/ku/webmovie'||path.indexOf('/channel/')===0||path.indexOf('/category')===0))"
        +"||(host==='movie.youku.com'&&path==='/')||(host==='so.youku.com'&&path.indexOf('/search_video/')===0);"
        +"if(!listing)return '[]';"
        +CARDS+"}catch(e){return '[]';}})()";
    static final String EPISODES="(function(){try{"
        +"if(location.protocol!=='https:'||location.hostname!=='v.youku.com')return '[]';"
        +COMMON
        +"var selector='[class*=episode],[class*=series],[class*=Episode]',group=null;"
        +"for(var j=0;j<a.length&&j<2500;j++){var h=publicVideo(a[j]);if(h.split('?')[0]==='https://v.youku.com'+location.pathname&&visible(a[j])){var p=a[j].parentElement&&a[j].parentElement.closest(selector);if(p&&p.querySelectorAll('a[href]').length>1){if(group&&group!==p)return '[]';group=p;}}}"
        +"if(!group)return '[]';a=group.querySelectorAll('a[href]');"
        +"for(var i=0;i<a.length&&i<2500&&out.length<100;i++){var e=a[i],href=publicVideo(e),name=text(e);"
        +"if(!/^第[0-9]{1,4}[集期]$/.test(name)&&!(/^[0-9]{1,4}$/.test(name)))continue;"
        +"if(href.indexOf('https://v.youku.com/v_show/id_')!==0||seen[href]||!visible(e))continue;"
        +"seen[href]=1;out.push({title:name,videoLink:href});}return JSON.stringify(out);}catch(e){return '[]';}})()";
    static List<TitleItem> parse(String raw){
        LinkedHashMap<String,TitleItem> result=new LinkedHashMap<>();
        if(raw==null||raw.length()>400000)return new ArrayList<>();
        try{
            Object decoded=new JSONTokener(raw).nextValue();
            if(!(decoded instanceof String))return new ArrayList<>();
            JSONArray a=new JSONArray((String)decoded);
            for(int i=0;i<Math.min(100,a.length());i++){
                JSONObject row=a.optJSONObject(i);TitleItem item=TitleItem.parse(row);
                if(item!=null)result.put(item.url,item);
            }
        }catch(Exception ignored){}
        return new ArrayList<>(result.values());
    }
    static boolean matchesSearch(String url,String query){
        if(!searchPage(url))return false;
        String expected=TvRoutes.search(query);if(expected==null)return false;
        try{return new java.net.URI(expected).getPath().equals(new java.net.URI(url).getPath());}
        catch(Exception e){return false;}
    }
    static boolean searchPage(String url){
        if(!NavigationPolicy.allows(url))return false;
        try{
            java.net.URI u=new java.net.URI(url);
            return "so.youku.com".equalsIgnoreCase(u.getHost())&&u.getPath().startsWith("/search_video/");
        }catch(Exception e){return false;}
    }
}
