package com.ukoo.tv;
import org.junit.Test;
import static org.junit.Assert.*;
public class PlayerPageGuardTest {
    private static final String A="https://v.youku.com/v_show/id_X1.html";
    private static final String B="https://v.youku.com/v_show/id_X2.html";
    @Test public void bindExactPath(){
        String js=PlayerPageGuard.bind(A+"?token=ignored","(function(){return 'ok';})()");
        assertTrue(js.contains("location.pathname!=='/v_show/id_X1.html'"));
        assertFalse(js.contains("token"));assertNull(PlayerPageGuard.bind("https://v.youku.com.evil.example/v_show/id_X1.html","x"));
        assertNull(PlayerPageGuard.bind(A,null));
    }
    @Test public void belongsToSelectedTitle(){
        assertTrue(PlayerPageGuard.owns(A,A+"?token=ignored"));
        assertFalse(PlayerPageGuard.owns(A,B));
        assertTrue(PlayerPageGuard.owns("https://v.youku.com/v_nextstage/id_series.html?s=series",B+"?s=series"));
        assertFalse(PlayerPageGuard.owns(A+"?s=a",B+"?s=b"));
        assertFalse(PlayerPageGuard.owns(A+"?s=a","https://v.youku.com.evil.example/v_show/id_X2.html?s=a"));
        assertFalse(PlayerPageGuard.owns(null,A));
    }
}
