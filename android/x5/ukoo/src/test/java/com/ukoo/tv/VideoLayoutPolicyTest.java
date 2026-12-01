package com.ukoo.tv;
import org.junit.Test;
import static org.junit.Assert.*;
public class VideoLayoutPolicyTest {
    @Test public void contain(){
        assertArrayEquals(new int[]{1920,1080},VideoLayoutPolicy.fit(1920,1080,1280,720));
        assertArrayEquals(new int[]{1440,1080},VideoLayoutPolicy.fit(1920,1080,640,480));
        assertArrayEquals(new int[]{1920,800},VideoLayoutPolicy.fit(1920,1080,1920,800));
        assertArrayEquals(new int[]{608,1080},VideoLayoutPolicy.fit(1920,1080,1080,1920));
        assertNull(VideoLayoutPolicy.fit(0,1080,1280,720));
        assertNull(VideoLayoutPolicy.fit(1920,1080,0,720));
    }
    @Test public void refusedDirectory(){
        assertTrue(VideoLayoutPolicy.stopCatalogue(401));assertTrue(VideoLayoutPolicy.stopCatalogue(403));
        assertTrue(VideoLayoutPolicy.stopCatalogue(429));assertFalse(VideoLayoutPolicy.stopCatalogue(500));assertFalse(VideoLayoutPolicy.stopCatalogue(200));
    }
}
