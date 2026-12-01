package com.ukoo.probe;
import org.junit.Test;
import static org.junit.Assert.*;

public class ProbePolicyTest {
    @Test public void officialOnly(){
        assertTrue(ProbePolicy.allows(ProbePolicy.HOME));
        assertTrue(ProbePolicy.allows(ProbePolicy.ACCOUNT));
        assertTrue(ProbePolicy.allows(ProbePolicy.SEARCH));
        assertFalse(ProbePolicy.allows("http://www.youku.com"));
        assertFalse(ProbePolicy.allows("https://youku.com.evil.example"));
        assertFalse(ProbePolicy.allows("https://x@www.youku.com"));
        assertFalse(ProbePolicy.allows("https://www.youku.com:8443"));
        assertFalse(ProbePolicy.allows("file:///data/local/tmp"));
        assertFalse(ProbePolicy.allows(null));
    }
    @Test public void actualEngine(){
        assertEquals("SYSTEM",ProbePolicy.engine(false,false,false,0));
        assertEquals("X5_CONFIRMED",ProbePolicy.engine(true,true,true,45000));
        assertFalse(ProbePolicy.verifiedX5(false,true,45000));
        assertFalse(ProbePolicy.verifiedX5(true,false,45000));
        assertFalse(ProbePolicy.verifiedX5(true,true,0));
    }
}
