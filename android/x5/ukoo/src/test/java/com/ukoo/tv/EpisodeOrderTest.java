package com.ukoo.tv;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Arrays;
public class EpisodeOrderTest {
    private String url(int n){return "https://v.youku.com/v_show/id_X"+n+".html";}
    @Test public void nextRequiresExactNumber(){
        assertEquals(1,EpisodeOrder.nextIndex(Arrays.asList("第1集","第2集","第3集"),Arrays.asList(url(1),url(2),url(3)),url(1)));
        assertEquals(-1,EpisodeOrder.nextIndex(Arrays.asList("1","3"),Arrays.asList(url(1),url(3)),url(1)));
        assertEquals(-1,EpisodeOrder.nextIndex(Arrays.asList("1","2","2"),Arrays.asList(url(1),url(2),url(3)),url(1)));
        assertEquals(-1,EpisodeOrder.nextIndex(Arrays.asList("1","2"),Arrays.asList(url(1),url(1)),url(1)));
        assertEquals(-1,EpisodeOrder.nextIndex(Arrays.asList("1","2"),Arrays.asList(url(1),url(2)),url(3)));
        assertEquals(-1,EpisodeOrder.nextIndex(Arrays.asList("1","2"),Arrays.asList(url(1),"http://v.youku.com/v_show/id_X2.html"),url(1)));
    }
    @Test public void speedBounds(){assertEquals("0.75",PlaybackRate.value(0));assertEquals("2",PlaybackRate.value(4));assertNull(PlaybackRate.value(-1));assertNull(PlaybackRate.value(5));}
}
