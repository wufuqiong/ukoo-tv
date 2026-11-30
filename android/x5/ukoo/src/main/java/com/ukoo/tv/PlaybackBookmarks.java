package com.ukoo.tv;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Local, bounded bookmarks for user-confirmed main-content playback. */
final class PlaybackBookmarks {
    static final class Entry {
        final TitleItem title;final String url;final int position,duration;
        Entry(TitleItem title,String url,int position,int duration){
            this.title=title;this.url=url;this.position=position;this.duration=duration;
        }
    }
    private final SharedPreferences prefs;
    PlaybackBookmarks(Context c){prefs=c.getSharedPreferences("tv_bookmarks",Context.MODE_PRIVATE);}
    List<Entry> all(){
        List<Entry> out=new ArrayList<>();
        try{
            JSONArray a=new JSONArray(prefs.getString("entries","[]"));
            for(int i=0;i<Math.min(60,a.length());i++){
                JSONObject row=a.optJSONObject(i);if(row==null)continue;
                TitleItem title=TitleItem.parse(row.optJSONObject("title"));
                String url=ResumePolicy.key(row.optString("url"));
                int pos=row.optInt("position",-1),dur=row.optInt("duration",-1);
                if(title!=null&&url!=null&&ResumePolicy.valid(pos,dur))out.add(new Entry(title,url,pos,dur));
            }
        }catch(Exception ignored){}
        return out;
    }
    Entry forTitle(TitleItem title){for(Entry e:all())if(e.title.url.equals(title.url))return e;return null;}
    Entry forVideo(String url){String key=ResumePolicy.key(url);if(key==null)return null;for(Entry e:all())if(e.url.equals(key))return e;return null;}
    void save(TitleItem title,String url,int pos,int dur){
        String key=ResumePolicy.key(url);
        if(title==null||key==null||!ResumePolicy.valid(pos,dur))return;
        List<Entry> entries=all();entries.removeIf(e->e.url.equals(key));entries.add(0,new Entry(title,key,pos,dur));write(entries);
    }
    void remove(String url){
        String key=ResumePolicy.key(url);if(key==null)return;
        List<Entry> entries=all();entries.removeIf(e->e.url.equals(key));write(entries);
    }
    void clear(){prefs.edit().remove("entries").apply();}
    private void write(List<Entry> entries){
        JSONArray a=new JSONArray();
        for(int i=0;i<Math.min(60,entries.size());i++){
            Entry e=entries.get(i);
            try{a.put(new JSONObject().put("title",e.title.json()).put("url",e.url).put("position",e.position).put("duration",e.duration));}catch(Exception ignored){}
        }
        prefs.edit().putString("entries",a.toString()).apply();
    }
}
