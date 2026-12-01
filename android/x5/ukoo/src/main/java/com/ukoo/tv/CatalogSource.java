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
    private final PosterDiskCache disk;
    private final LinkedHashMap<String,PageEntry> pages=new LinkedHashMap<>(16,0.75f,true);
    private static final long PAGE_TTL=5*60*1000L;
    private static final class PageEntry {
        final List<TitleItem> items;final long saved=android.os.SystemClock.elapsedRealtime();
        PageEntry(List<TitleItem> items){this.items=new ArrayList<>(items);}
    }
    CatalogSource(android.content.Context context){disk=new PosterDiskCache(new java.io.File(context.getCacheDir(),"public_posters"));}
    private final ThreadPoolExecutor data=pool(1,2);
    private final ThreadPoolExecutor pictures=pool(3,200);
    private static ThreadPoolExecutor pool(int threads,int limit){
        return new ThreadPoolExecutor(threads,threads,0L,TimeUnit.MILLISECONDS,new LinkedBlockingQueue<>(limit),new ThreadPoolExecutor.AbortPolicy());
    }
    // A newly selected screen does not wait for old queued pages/posters.
    void cancelQueued(){data.getQueue().clear();pictures.getQueue().clear();}
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final LruCache<String,Bitmap> images=new LruCache<String,Bitmap>(12*1024*1024){
        @Override protected int sizeOf(String key,Bitmap value){return value.getByteCount();}
    };
    private volatile boolean closed,accessDenied;
    boolean accessDenied(){return accessDenied;}
    void allowRetry(){accessDenied=false;}
    private static final class HttpStatus extends java.io.IOException {
        final int status;HttpStatus(int status){super("HTTP response");this.status=status;}
    }
    void page(int category,int page,Result cb){
        if(closed)return;
        String cacheKey=category+":"+page;PageEntry hit=pages.get(cacheKey);
        if(hit!=null&&android.os.SystemClock.elapsedRealtime()-hit.saved<PAGE_TTL){ui.post(()->{if(!closed)cb.done(new ArrayList<>(hit.items),false);});return;}
        if(accessDenied){ui.post(()->{if(!closed)cb.done(new ArrayList<>(),true);});return;}
        try{data.execute(()->{
            List<TitleItem> result=new ArrayList<>();boolean failed=false;
            try{
                if(accessDenied)throw new java.io.IOException("directory unavailable");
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
            }catch(Exception error){failed=true;if(error instanceof HttpStatus&&VideoLayoutPolicy.stopCatalogue(((HttpStatus)error).status))accessDenied=true;}
            List<TitleItem> out=result;boolean error=failed;
            ui.post(()->{if(closed)return;if(!error){pages.put(cacheKey,new PageEntry(out));while(pages.size()>18)pages.remove(pages.keySet().iterator().next());}cb.done(out,error);});
        });}catch(java.util.concurrent.RejectedExecutionException busy){ui.post(()->{if(!closed)cb.done(new ArrayList<>(),true);});}
    }
    void search(String query,Result cb){
        String url=MetadataSearch.endpoint(query);
        if(closed||url==null){if(!closed)cb.done(new ArrayList<>(),true);return;}
        try{data.execute(()->{
            List<TitleItem> items=new ArrayList<>();boolean failed=false;
            try{items=MetadataSearch.parse(new String(read(url,2*1024*1024,"application/json"),java.nio.charset.StandardCharsets.UTF_8));}
            catch(Exception e){failed=true;}
            List<TitleItem> result=items;boolean error=failed;
            ui.post(()->{if(!closed)cb.done(result,error);});
        });}catch(java.util.concurrent.RejectedExecutionException e){ui.post(()->{if(!closed)cb.done(new ArrayList<>(),true);});}
    }
    void poster(String url,ImageResult cb){
        if(closed)return;
        String safe=CatalogPolicy.image(url);if(safe==null){cb.done(null);return;}
        Bitmap cached=images.get(safe);
        if(cached!=null){cb.done(cached);return;}
        try{pictures.execute(()->{
            Bitmap image=null;
            try{
                byte[] bytes=disk.read(safe);boolean downloaded=bytes==null;
                if(downloaded)bytes=read(safe,PosterDiskCache.MAX_ENTRY,"image/*");
                BitmapFactory.Options options=new BitmapFactory.Options();
                options.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
                if(options.outWidth<=0||options.outHeight<=0||options.outWidth>8192||options.outHeight>8192){if(!downloaded)disk.remove(safe);throw new java.io.IOException("invalid poster");}
                int sample=1;
                while(Math.max(options.outWidth,options.outHeight)/sample>480)sample*=2;
                options.inJustDecodeBounds=false;options.inSampleSize=sample;
                image=BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
                if(image!=null&&!closed){images.put(safe,image);if(downloaded)disk.write(safe,bytes);}else if(!downloaded&&image==null)disk.remove(safe);
            }catch(Exception ignored){}
            Bitmap out=image;
            ui.post(()->{if(!closed)cb.done(out);});
        });}catch(java.util.concurrent.RejectedExecutionException busy){ui.post(()->{if(!closed)cb.done(null);});}
    }
    private static byte[] read(String address,int limit,String accept)throws Exception{
        long start=android.os.SystemClock.elapsedRealtime();
        HttpsURLConnection connection=(HttpsURLConnection)new URL(address).openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(8000);connection.setReadTimeout(10000);
        connection.setUseCaches(false);
        connection.setRequestProperty("Accept",accept);
        connection.setRequestProperty("User-Agent","UkooTV/0.7.2");
        try{
            int code=connection.getResponseCode();if(code!=200)throw new HttpStatus(code);
            int length=connection.getContentLength();
            if(length>limit)throw new java.io.IOException("response too large");
            try(InputStream in=connection.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];int n,total=0;
                while((n=in.read(buffer))!=-1){
                    total+=n;if(total>limit||android.os.SystemClock.elapsedRealtime()-start>25000)throw new java.io.IOException("response limit");
                    out.write(buffer,0,n);
                }
                return out.toByteArray();
            }
        }finally{connection.disconnect();}
    }
    void close(){closed=true;data.shutdownNow();pictures.shutdownNow();images.evictAll();pages.clear();}
}
