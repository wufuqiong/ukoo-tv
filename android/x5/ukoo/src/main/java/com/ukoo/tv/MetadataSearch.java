package com.ukoo.tv;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Public metadata index used by upstream utao search.js. Only official Youku
 * title links are accepted. No proxy, credentials, alternate playback or retry
 * of a denied request. The index is not a provider-supported catalogue API.
 */
final class MetadataSearch {
    private MetadataSearch(){}
    static String endpoint(String query){
        if(query==null)return null;String q=query.trim();
        if(q.isEmpty()||q.length()>100)return null;
        try{return "https://api.so.360kan.com/index?kw="+URLEncoder.encode(q,StandardCharsets.UTF_8.name());}
        catch(java.io.UnsupportedEncodingException e){return null;}
    }
    static String firstDirectLink(Object value){
        if(value instanceof String)return CatalogPolicy.video((String)value);
        if(!(value instanceof JSONArray))return null;
        JSONArray entries=(JSONArray)value;
        for(int i=0;i<Math.min(30,entries.length());i++){
            Object entry=entries.opt(i);
            Object url=entry instanceof JSONObject?((JSONObject)entry).opt("url"):entry;
            if(url instanceof String){String safe=CatalogPolicy.video((String)url);if(safe!=null)return safe;}
        }
        return null;
    }
    static List<TitleItem> parse(String json)throws Exception{
        JSONArray rows=new JSONObject(json).getJSONObject("data").getJSONObject("longData").getJSONArray("rows");
        LinkedHashMap<String,TitleItem> out=new LinkedHashMap<>();
        for(int i=0;i<Math.min(100,rows.length());i++){
            JSONObject row=rows.optJSONObject(i);if(row==null)continue;
            JSONObject links=row.optJSONObject("playlinks");if(links==null)continue;
            String link=firstDirectLink(links.opt("youku"));
            if(link==null||!(row.opt("titleTxt") instanceof String))continue;
            // Index posters may be hosted elsewhere; existing strict image policy deliberately rejects them.
            TitleItem item=TitleItem.parse(new JSONObject().put("title",row.optString("titleTxt"))
                .put("summary",row.optString("year")).put("videoLink",link).put("img",row.optString("cover")));
            if(item!=null)out.put(item.url,item);
        }
        return new ArrayList<>(out.values());
    }
}
