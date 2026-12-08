package io.swagger.v3.jaxrs2.util;

import org.testng.annotations.Test;

import javax.ws.rs.core.MultivaluedHashMap;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertNotNull;

public class ServletUtilsTest {

    @Test(description = "convert query parameters to multivaluedmap")
    public void convertWithRightOutputSize() throws Exception {

        Map<String, String[]> params = new HashMap<>();
        params.put("key1", new String[]{"value1", "value2"});
        params.put("key2", new String[]{"value2", "value3", "value4", "value4"});

        MultivaluedHashMap<String, String> multivaluedMap = ServletUtils.getQueryParams(params);
        assertEquals(multivaluedMap.size(), 2);
        assertEquals(multivaluedMap.get("key1").size(), 2);
        assertEquals(multivaluedMap.get("key2").size(), 4);
        assertTrue(multivaluedMap.containsKey("key1"));
        assertTrue(multivaluedMap.containsKey("key2"));
    }

    @Test(description = "convert query parameters to multivaluedmap without decoding them a second time")
    public void convertKeepsContainerDecodedValues() throws Exception {

        // getParameterMap() is already decoded by the servlet container, e.g. for
        // ?key1%26=value1&key1%26=value2%3F&token=a%2Bb%2540c&pct=50%25
        Map<String, String[]> params = new HashMap<>();
        params.put("key1&", new String[]{"value1", "value2?"});
        params.put("token", new String[]{"a+b%40c"});
        params.put("pct", new String[]{"50%"});

        MultivaluedHashMap<String, String> multivaluedHashMap = ServletUtils.getQueryParams(params);
        assertEquals(multivaluedHashMap.size(), 3);
        assertNotNull(multivaluedHashMap.get("key1&"));
        assertEquals(multivaluedHashMap.get("key1&"), Arrays.asList("value1", "value2?"));
        assertEquals(multivaluedHashMap.get("token"), Collections.singletonList("a+b%40c"));
        assertEquals(multivaluedHashMap.get("pct"), Collections.singletonList("50%"));
    }

}
