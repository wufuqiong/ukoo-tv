package com.ukoo.tv;

import org.junit.Test;
import static org.junit.Assert.*;

public class TvRoutesTest {
    @Test public void categoriesAreOfficial() {
        for(int i=0;i<6;i++) assertTrue(NavigationPolicy.allows(TvRoutes.category(i)));
        assertNull(TvRoutes.category(-1));
        assertNull(TvRoutes.category(6));
        assertTrue(TvRoutes.category(2).endsWith("type_%E7%BB%BC%E8%89%BA"));
    }
    @Test public void searchEscapesUserInput() {
        String url=TvRoutes.search("电影 /?&#");
        assertEquals("https://so.youku.com/search_video/q_%E7%94%B5%E5%BD%B1%20%2F%3F%26%23",url);
        assertTrue(NavigationPolicy.allows(url));
        assertNull(TvRoutes.search("  "));
        assertNull(TvRoutes.search(null));
        assertNull(TvRoutes.search(new String(new char[101]).replace('\0','a')));
    }
    @Test public void loginScopeAndResult() {
        assertTrue(TvRoutes.isAccountPage(NavigationPolicy.ACCOUNT));
        assertTrue(TvRoutes.isAccountPage("https://www.youku.com/ku/usc/index"));
        assertFalse(TvRoutes.isAccountPage("https://www.youku.com/"));
        assertFalse(TvRoutes.isAccountPage("https://www.youku.com/ku/usc/index/extra"));
        assertFalse(TvRoutes.isAccountPage("https://www.youku.com.evil.example/ku/usc/index"));
        assertFalse(TvRoutes.isAccountPage("http://www.youku.com/ku/usc/index"));
        assertTrue(OfficialLogin.opened("\"opened\""));
        assertFalse(OfficialLogin.opened("\"not_found\""));
        assertFalse(OfficialLogin.opened(null));
    }
}
