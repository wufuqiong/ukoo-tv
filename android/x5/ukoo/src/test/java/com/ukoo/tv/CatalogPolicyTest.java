package com.ukoo.tv;
import org.junit.Test;
import static org.junit.Assert.*;
public class CatalogPolicyTest {
    @Test public void publicEndpoint() {
        assertTrue(CatalogPolicy.endpoint(0,1).startsWith("https://www.youku.com/category/data?"));
        assertTrue(CatalogPolicy.endpoint(5,20).endsWith("pageNo=20"));
        assertNull(CatalogPolicy.endpoint(-1,1));assertNull(CatalogPolicy.endpoint(6,1));assertNull(CatalogPolicy.endpoint(0,21));
    }
    @Test public void canonicalVideo() {
        assertEquals("https://v.youku.com/v_show/id_Xabc=.html?s=abc",CatalogPolicy.video("//v.youku.com/v_show/id_Xabc=.html?token=secret&s=abc"));
        assertEquals("https://v.youku.com/v_nextstage/id_abc.html",CatalogPolicy.video("https://v.youku.com/v_nextstage/id_abc.html#fragment"));
        assertNull(CatalogPolicy.video("https://v.youku.com.evil.example/v_show/id_abc.html"));
        assertNull(CatalogPolicy.video("http://v.youku.com/v_show/id_abc.html"));
        assertNull(CatalogPolicy.video("https://v.youku.com/account"));
        assertNull(CatalogPolicy.video("https://user@v.youku.com/v_show/id_abc.html"));
        assertNull(CatalogPolicy.video("https://v.youku.com:8443/v_show/id_abc.html"));
    }
    @Test public void posters() {
        assertEquals("https://img.alicdn.com/a.jpg",CatalogPolicy.image("//img.alicdn.com/a.jpg?secret=x"));
        assertNotNull(CatalogPolicy.image("https://r1.ykimg.com/a.png"));
        assertNull(CatalogPolicy.image("https://alicdn.com.evil.example/a.jpg"));
        assertNull(CatalogPolicy.image("http://img.alicdn.com/a.jpg"));
        assertNull(CatalogPolicy.image("file:///a.jpg"));
    }
    @Test public void fixedPlayerCommands() {
        assertNotNull(PlayerControls.script(0));assertNotNull(PlayerControls.script(1));assertNotNull(PlayerControls.script(2));assertNull(PlayerControls.script(3));
        assertTrue(PlayerControls.script(0).contains("v.youku.com"));
    }
}
