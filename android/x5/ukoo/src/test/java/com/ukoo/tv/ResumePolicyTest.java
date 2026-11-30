package com.ukoo.tv;
import org.junit.Test;
import static org.junit.Assert.*;
public class ResumePolicyTest {
    @Test public void exactEpisode(){
        assertEquals("https://v.youku.com/v_show/id_Xabc=.html",ResumePolicy.key("https://v.youku.com/v_show/id_Xabc=.html?s=series&token=secret"));
        assertNull(ResumePolicy.key("https://v.youku.com/v_nextstage/id_abc.html"));
        assertNull(ResumePolicy.key("https://v.youku.com.evil.example/v_show/id_abc.html"));
        assertNull(ResumePolicy.key("http://v.youku.com/v_show/id_abc.html"));
    }
    @Test public void bounds(){
        assertTrue(ResumePolicy.valid(30,1800));assertFalse(ResumePolicy.valid(5,1800));
        assertFalse(ResumePolicy.valid(1790,1800));assertFalse(ResumePolicy.valid(40,90));
        assertFalse(ResumePolicy.valid(50,86401));assertTrue(ResumePolicy.sameDuration(1800,1803));
        assertFalse(ResumePolicy.sameDuration(1800,1804));
        assertEquals("01:05",ResumePolicy.time(65));assertEquals("1:01:01",ResumePolicy.time(3661));
    }
    @Test public void layout(){
        assertEquals(3,TvLayout.columns(480));assertEquals(6,TvLayout.columns(960));assertEquals(7,TvLayout.columns(1920));
        assertTrue(TvLayout.posterHeight(480,3)>=120);assertTrue(TvLayout.posterHeight(3840,7)<=250);
    }
}
