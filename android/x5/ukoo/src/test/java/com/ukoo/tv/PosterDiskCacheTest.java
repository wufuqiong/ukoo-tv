package com.ukoo.tv;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;
import java.io.File;

public class PosterDiskCacheTest {
    @Rule public TemporaryFolder folder=new TemporaryFolder();
    @Test public void roundTripAndExpiry() throws Exception{
        File dir=folder.newFolder();PosterDiskCache cache=new PosterDiskCache(dir);
        assertNull(cache.read("a"));cache.write("a",new byte[]{1,2});assertArrayEquals(new byte[]{1,2},cache.read("a"));
        cache.write("a",new byte[]{3});assertArrayEquals(new byte[]{3},cache.read("a"));
        cache.remove("a");assertNull(cache.read("a"));cache.write("a",new byte[]{4});
        for(File f:dir.listFiles())assertTrue(f.setLastModified(System.currentTimeMillis()-PosterDiskCache.TTL_MS-10000));
        assertNull(cache.read("a"));
    }
    @Test public void bounded()throws Exception{
        File dir=folder.newFolder();PosterDiskCache cache=new PosterDiskCache(dir);
        cache.write("oversize",new byte[PosterDiskCache.MAX_ENTRY+1]);assertNull(cache.read("oversize"));
        byte[] bytes=new byte[PosterDiskCache.MAX_ENTRY];
        for(int i=0;i<12;i++)cache.write("k"+i,bytes);
        long total=0;for(File f:dir.listFiles())total+=f.length();
        assertTrue(total<=PosterDiskCache.MAX_BYTES);
    }
}
