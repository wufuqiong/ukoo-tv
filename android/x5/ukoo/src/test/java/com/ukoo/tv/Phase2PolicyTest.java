package com.ukoo.tv;
import org.junit.Test;
import static org.junit.Assert.*;
public class Phase2PolicyTest {
    private static final String PAGE="https://v.youku.com/v_show/id_test.html";
    private static final String ORIGIN="https://v.youku.com";
    private static final String MEDIA="android.webkit.resource.PROTECTED_MEDIA_ID";
    @Test public void officialAccountAndPlayer() {
        assertTrue(NavigationPolicy.allows(NavigationPolicy.ACCOUNT));
        assertTrue(NavigationPolicy.allowsPlayerPage(PAGE));
        assertFalse(NavigationPolicy.allowsPlayerPage(NavigationPolicy.ACCOUNT));
        assertFalse(NavigationPolicy.allowsPlayerPage("https://v.youku.com.example/"));
    }
    @Test public void onlyProtectedMediaFromPlayer() {
        assertTrue(NavigationPolicy.allowsProtectedMedia(PAGE,ORIGIN,new String[]{MEDIA}));
        assertFalse(NavigationPolicy.allowsProtectedMedia(PAGE,"https://evil.example",new String[]{MEDIA}));
        assertFalse(NavigationPolicy.allowsProtectedMedia(NavigationPolicy.ACCOUNT,ORIGIN,new String[]{MEDIA}));
        assertFalse(NavigationPolicy.allowsProtectedMedia(PAGE,ORIGIN,new String[]{MEDIA,"android.webkit.resource.AUDIO_CAPTURE"}));
        assertFalse(NavigationPolicy.allowsProtectedMedia(PAGE,ORIGIN,new String[]{"android.webkit.resource.VIDEO_CAPTURE"}));
        assertFalse(NavigationPolicy.allowsProtectedMedia(PAGE,ORIGIN,null));
        assertFalse(NavigationPolicy.allowsProtectedMedia(PAGE,"http://v.youku.com",new String[]{MEDIA}));
    }
}
