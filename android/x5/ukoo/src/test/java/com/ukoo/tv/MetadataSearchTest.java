package com.ukoo.tv;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.List;

public class MetadataSearchTest {
    @Test public void upstreamFormatsAndCanonicalization()throws Exception{
        String json="{\"data\":{\"longData\":{\"rows\":["
            +"{\"titleTxt\":\"示例\",\"year\":\"2024\",\"playlinks\":{\"youku\":\"https://v.youku.com/v_show/id_X1.html?token=private&s=series\"}},"
            +"{\"titleTxt\":\"重复\",\"playlinks\":{\"youku\":[{\"url\":\"https://v.youku.com/v_show/id_X1.html?s=series\"}]}},"
            +"{\"titleTxt\":\"示例2\",\"playlinks\":{\"youku\":[{\"url\":\"//v.youku.com/v_nextstage/id_X2.html\"}]}},"
            +"{\"titleTxt\":\"其他平台\",\"playlinks\":{\"other\":\"https://v.youku.com/v_show/id_X3.html\"}},"
            +"{\"titleTxt\":\"恶意\",\"playlinks\":{\"youku\":\"https://v.youku.com.evil.example/v_show/id_X4.html\"}},"
            +"{\"titleTxt\":\"空白\",\"playlinks\":{\"youku\":[]}}]}}}";
        List<TitleItem> items=MetadataSearch.parse(json);
        assertEquals(2,items.size());
        assertEquals("https://v.youku.com/v_show/id_X1.html?s=series",items.get(0).url);
        assertEquals("https://v.youku.com/v_nextstage/id_X2.html",items.get(1).url);
    }
    @Test public void laterDirectLink() throws org.json.JSONException {
        org.json.JSONArray links=new org.json.JSONArray()
            .put(new org.json.JSONObject().put("url","https://redirect.example/"))
            .put(new org.json.JSONObject().put("url","https://v.youku.com/v_show/id_X2.html?token=private"))
            .put("https://v.youku.com/v_show/id_X3.html");
        assertEquals("https://v.youku.com/v_show/id_X2.html",MetadataSearch.firstDirectLink(links));
        assertNull(MetadataSearch.firstDirectLink(new org.json.JSONArray().put("https://www.youku.com/")));
        assertNull(MetadataSearch.firstDirectLink(new org.json.JSONObject().put("url","https://v.youku.com/v_show/id_X2.html")));
    }
    @Test public void empty()throws Exception{
        assertTrue(MetadataSearch.parse("{\"data\":{\"longData\":{\"rows\":[]}}}").isEmpty());
    }
    @Test(expected=org.json.JSONException.class) public void malformed()throws Exception{
        MetadataSearch.parse("{\"data\":{\"longData\":{\"rows\":{}}}}");
    }
    @Test public void queryBounds(){
        assertNull(MetadataSearch.endpoint(null));assertNull(MetadataSearch.endpoint("  "));
        assertTrue(MetadataSearch.endpoint("三体").endsWith("%E4%B8%89%E4%BD%93"));
    }
}
