package com.ukoo.tv;
import org.junit.Test;
import static org.junit.Assert.*;

public class BasicPlaybackAdapterTest {
    @Test public void basicControlsAreBoundToActualOfficialPage(){
        String url="https://www.youku.com/example-play?session=private";
        String script=YoukuControls.bind(url,YoukuControls.STATUS);
        assertNotNull(script);
        assertTrue(script.contains("location.hostname!==\"www.youku.com\""));
        assertTrue(script.contains("location.pathname!==\"/example-play\""));
        assertFalse(script.contains("session=private"));
        assertNull(YoukuControls.bind("https://www.youku.com.evil.example/example-play",YoukuControls.STATUS));
        assertNull(YoukuControls.bind("http://www.youku.com/example-play",YoukuControls.STATUS));
        assertFalse(NavigationPolicy.allowsPlayerPage(url));
        assertFalse(NavigationPolicy.allowsProtectedMedia(url,"https://v.youku.com",new String[]{"android.webkit.resource.PROTECTED_MEDIA_ID"}));
        assertNull(ResumePolicy.key(url));
    }
    @Test public void fitRequiresMeasuredViewportOnlyForAutomatic(){
        assertNull(VideoGeometry.fit("v.youku.com","/example-play",0,0,true));
        assertNotNull(VideoGeometry.fit("v.youku.com","/example-play",0,0));
        String script=VideoGeometry.fit("v.youku.com","/example-play",1920,952,true);
        assertTrue(script.contains("Math.floor(w*952/1920)"));
        assertTrue(script.contains("if(v.paused||v.ended)"));
        assertTrue(script.contains("challenge:true"));
    }
}
