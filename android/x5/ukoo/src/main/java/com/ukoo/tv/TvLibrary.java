package com.ukoo.tv;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.List;

/** Device-local list of public titles; not synchronized to the provider. */
final class TvLibrary {
    private final SharedPreferences prefs;
    TvLibrary(Context context){prefs=context.getSharedPreferences("tv_library",Context.MODE_PRIVATE);}
    List<TitleItem> items(String key){
        List<TitleItem> list=new ArrayList<>();
        try{
            JSONArray a=new JSONArray(prefs.getString(key,"[]"));
            for(int i=0;i<Math.min(a.length(),60);i++){
                TitleItem item=TitleItem.parse(a.optJSONObject(i));if(item!=null)list.add(item);
            }
        }catch(Exception ignored){}
        return list;
    }
    boolean favorite(TitleItem item){for(TitleItem x:items("favorites"))if(x.url.equals(item.url))return true;return false;}
    boolean toggle(TitleItem item){
        List<TitleItem> list=items("favorites");boolean existed=list.removeIf(x->x.url.equals(item.url));
        if(!existed)list.add(0,item);save("favorites",list);return !existed;
    }
    void opened(TitleItem item){
        List<TitleItem> list=items("recent");list.removeIf(x->x.url.equals(item.url));list.add(0,item);save("recent",list);
    }
    void importTitles(List<TitleItem> incoming){
        java.util.LinkedHashMap<String,TitleItem> merged=new java.util.LinkedHashMap<>();
        for(TitleItem item:incoming)if(item!=null&&!merged.containsKey(item.url))merged.put(item.url,item);
        for(TitleItem item:items("imported"))if(!merged.containsKey(item.url))merged.put(item.url,item);
        save("imported",new ArrayList<>(merged.values()));
    }
    void clearImported(){prefs.edit().remove("imported").apply();}
    void clearRecent(){prefs.edit().remove("recent").apply();}
    private void save(String key,List<TitleItem> list){
        JSONArray a=new JSONArray();
        for(int i=0;i<Math.min(60,list.size());i++)try{a.put(list.get(i).json());}catch(Exception ignored){}
        prefs.edit().putString(key,a.toString()).apply();
    }
}
