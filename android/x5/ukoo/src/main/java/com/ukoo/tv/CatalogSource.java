package com.ukoo.tv;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.HttpsURLConnection;

/** No cookies, authorization headers, device spoofing, redirects, or third-party data proxy. */
final class CatalogSource {
    interface Result {void done(List<TitleItem> items,boolean failed);}
    interface ImageResult {void done(Bitmap bitmap);}
    private final ThreadPoolExecutor data=pool(1,2);
    private final ThreadPoolExecutor pictures=pool(3,200);
    private static ThreadPoolExecutor pool(int threads,int limit){
        return new ThreadPoolExecutor(threads,threads,0L,TimeUnit.MILLISECONDS,new LinkedBlockingQueue<>(limit),new ThreadPoolExecutor.DiscardOldestPolicy());
    }
    // A newly selected screen does not wait for old queued pages/posters.
    void cancelQueued(){data.getQueue().clear();pictures.getQueue().clear();}
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final LruCache<String,Bitmap> images=new LruCache<String,Bitmap>(12*1024*1024){
        @Override protected int sizeOf(String key,Bitmap value){return value.getByteCount();}
    };
    private volatile boolean closed;
    void page(int category,int page,Result cb){
        if(closed)return;
        data.execute(()->{
            List<TitleItem> result=new ArrayList<>();boolean failed=false;
            try{
                String url=CatalogPolicy.endpoint(category,page);
                if(url==null)throw new IllegalArgumentException();
                byte[] bytes=read(url,2*1024*1024,"application/json");
                JSONObject object=new JSONObject(new String(bytes,java.nio.charset.StandardCharsets.UTF_8));
                JSONArray rows=object.getJSONObject("data").getJSONObject("filterData").getJSONArray("listData");
                LinkedHashMap<String,TitleItem> unique=new LinkedHashMap<>();
                for(int i=0;i<Math.min(rows.length(),60);i++){
                    TitleItem item=TitleItem.parse(rows.optJSONObject(i));
                    if(item!=null)unique.put(item.url,item);
                }
                result.addAll(unique.values());
                if(rows.length()>0&&result.isEmpty())failed=true;
            }catch(Exception error){failed=true;}
            List<TitleItem> out=result;boolean error=failed;
            ui.post(()->{if(!closed)cb.done(out,error);});
        });
    }
    void poster(String url,ImageResult cb){
        if(closed||url==null)return;
        String safe=CatalogPolicy.image(url);if(safe==null)return;
        Bitmap cached=images.get(safe);
        if(cached!=null){cb.done(cached);return;}
        pictures.execute(()->{
            Bitmap image=null;
            try{
                byte[] bytes=read(safe,3*1024*1024,"image/*");
                BitmapFactory.Options options=new BitmapFactory.Options();
                options.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
                if(options.outWidth<=0||options.outHeight<=0||options.outWidth>8192||options.outHeight>8192)return;
                int sample=1;
                while(Math.max(options.outWidth,options.outHeight)/sample>480)sample*=2;
                options.inJustDecodeBounds=false;options.inSampleSize=sample;
                image=BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
                if(image!=null&&!closed)images.put(safe,image);
            }catch(Exception ignored){}
            Bitmap out=image;
            ui.post(()->{if(!closed&&out!=null)cb.done(out);});
        });
    }
    private static byte[] read(String address,int limit,String accept)throws Exception{
        HttpsURLConnection connection=(HttpsURLConnection)new URL(address).openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(8000);connection.setReadTimeout(10000);
        connection.setUseCaches(false);
        connection.setRequestProperty("Accept",accept);
        connection.setRequestProperty("User-Agent","UkooTV/0.5.0");
        try{
            if(connection.getResponseCode()!=200)throw new java.io.IOException("HTTP response");
            int length=connection.getContentLength();
            if(length>limit)throw new java.io.IOException("response too large");
            try(InputStream in=connection.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];int n,total=0;
                while((n=in.read(buffer))!=-1){
                    total+=n;if(total>limit)throw new java.io.IOException("response too large");
                    out.write(buffer,0,n);
                }
                return out.toByteArray();
            }
        }finally{connection.disconnect();}
    }
    void close(){closed=true;data.shutdownNow();pictures.shutdownNow();images.evictAll();}
}
