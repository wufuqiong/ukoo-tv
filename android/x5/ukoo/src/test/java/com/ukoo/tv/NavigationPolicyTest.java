package com.ukoo.tv;

import org.junit.Test;
import static org.junit.Assert.*;

public class NavigationPolicyTest {
    @Test public void allowsOfficialHttps() {
        for (String url : new String[] { NavigationPolicy.HOME,
            "https://v.youku.com/v_show/id_example.html", "https://m.youku.com/",
            "HTTPS://WWW.YOUKU.COM:443/" }) assertTrue(url, NavigationPolicy.allows(url));
    }
    @Test public void deniesUntrustedNavigation() {
        for (String url : new String[] { null, "", "http://www.youku.com/",
            "https://youku.com.evil.example/", "https://evilyouku.com/",
            "https://www.youku.com@evil.example/", "https://evil.example@www.youku.com/",
            "https://www.youku.com:444/", "file:///etc/passwd", "content://foo",
            "javascript:alert(1)", "intent://www.youku.com", "//www.youku.com/",
            "https://www.youku.com\\@evil.example/", "https://www.youku.com./" })
            assertFalse(String.valueOf(url), NavigationPolicy.allows(url));
    }
}
