package com.ukoo.tv;

import org.json.JSONObject;
import org.json.JSONException;

final class TitleItem {
    final String name,summary,url,image;
    TitleItem(String name,String summary,String url,String image){
        this.name=name;this.summary=summary;this.url=url;this.image=image;
    }
    static TitleItem parse(JSONObject row){
        if(row==null)return null;
        String url=CatalogPolicy.video(row.optString("videoLink",""));
        String name=clean(row.optString("title",""),100);
        if(url==null||name.isEmpty())return null;
        return new TitleItem(name,clean(row.optString("summary",""),180),url,CatalogPolicy.image(row.optString("img","")));
    }
    private static String clean(String value,int max){
        String s=value.replaceAll("[\\p{Cntrl}\\u202A-\\u202E\\u2066-\\u2069]","").trim();
        return s.length()>max?s.substring(0,max):s;
    }
    JSONObject json() throws JSONException {
        return new JSONObject().put("title",name).put("summary",summary).put("videoLink",url).put("img",image==null?"":image);
    }
}
