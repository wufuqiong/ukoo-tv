package com.ukoo.tv;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Comparator;

/** Bounded disposable public-poster cache. Never stores cookies, auth or stream data. */
final class PosterDiskCache {
    static final long MAX_BYTES=32L*1024*1024;
    static final long TTL_MS=7L*24*60*60*1000;
    static final int MAX_ENTRY=3*1024*1024;
    private final File dir;
    PosterDiskCache(File dir){this.dir=dir;}
    private File file(String url)throws Exception{
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8));
        StringBuilder name=new StringBuilder();
        for(byte b:digest)name.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        return new File(dir,name+".poster");
    }
    synchronized byte[] read(String url){
        try{
            File f=file(url);long age=System.currentTimeMillis()-f.lastModified();
            if(!f.isFile())return null;
            if(age<0||age>TTL_MS||f.length()<=0||f.length()>MAX_ENTRY){f.delete();return null;}
            try(FileInputStream in=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] b=new byte[8192];int n,total=0;
                while((n=in.read(b))!=-1){total+=n;if(total>MAX_ENTRY)return null;out.write(b,0,n);}
                return out.toByteArray();
            }
        }catch(Exception ignored){return null;}
    }
    synchronized void remove(String url){try{file(url).delete();}catch(Exception ignored){}}
    synchronized void write(String url,byte[] bytes){
        if(bytes==null||bytes.length==0||bytes.length>MAX_ENTRY)return;
        File temp=null;
        try{
            if(!dir.isDirectory()&&!dir.mkdirs())return;
            File target=file(url);temp=new File(dir,target.getName()+".tmp");
            try(FileOutputStream out=new FileOutputStream(temp)){out.write(bytes);}
            if(!temp.renameTo(target)){temp.delete();return;}
            trim();
        }catch(Exception ignored){if(temp!=null)temp.delete();}
    }
    private void trim(){
        File[] files=dir.listFiles((d,n)->n.endsWith(".poster")||n.endsWith(".tmp"));
        if(files==null)return;
        long total=0,now=System.currentTimeMillis();
        for(File f:files){
            if(f.getName().endsWith(".tmp")||now-f.lastModified()>TTL_MS||f.lastModified()>now){f.delete();}
            if(f.exists())total+=f.length();
        }
        Arrays.sort(files,Comparator.comparingLong(File::lastModified));
        for(File f:files)if(total>MAX_BYTES&&f.exists()){long size=f.length();if(f.delete())total-=size;}
    }
}
