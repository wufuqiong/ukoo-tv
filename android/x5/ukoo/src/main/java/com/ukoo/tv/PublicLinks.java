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
        +"var a=document.querySelectorAll('a[href]'),out=[],seen={};";
    static final String SEARCH="(function(){try{"
        +"if(location.protocol!=='https:'||location.hostname!=='so.youku.com'||location.pathname.indexOf('/search_video/')!==0)return '[]';"
        +COMMON
        +"for(var i=0;i<a.length&&i<2500&&out.length<60;i++){var e=a[i],href=e.href||'';"
        +"if(href.indexOf('https://v.youku.com/v_show/id_')!==0&&href.indexOf('https://v.youku.com/v_nextstage/id_')!==0)continue;"
        +"if(seen[href]||!visible(e))continue;var im=e.querySelector('img');"
        +"var name=e.getAttribute('title')||(im&&im.getAttribute('alt'))||text(e);"
        +"if(!name||name.length>100||!im)continue;seen[href]=1;"
        +"out.push({title:name,videoLink:href,img:im.currentSrc||im.src||'',summary:''});}"
        +"return JSON.stringify(out);}catch(e){return '[]';}})()";
    static final String EPISODES="(function(){try{"
        +"if(location.protocol!=='https:'||location.hostname!=='v.youku.com')return '[]';"
        +COMMON
        +"for(var i=0;i<a.length&&i<2500&&out.length<100;i++){var e=a[i],href=e.href||'',name=text(e);"
        +"if(!/^第[0-9]{1,4}[集期]$/.test(name)&&!(/^[0-9]{1,4}$/.test(name)&&e.closest('[class*=episode],[class*=series],[class*=Episode]')))continue;"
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
