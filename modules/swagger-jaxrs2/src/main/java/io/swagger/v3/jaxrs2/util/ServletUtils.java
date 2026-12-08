package io.swagger.v3.jaxrs2.util;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.core.MultivaluedHashMap;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ServletUtils {

    public static MultivaluedHashMap<String, String> getQueryParams(Map<String, String[]> parameterMap) {
        MultivaluedHashMap<String, String> queryParameters = new MultivaluedHashMap<>();

        if (parameterMap.size() == 0) {
            return queryParameters;
        }

        // the servlet container has already decoded getParameterMap() names and values
        for (Map.Entry<String, String[]> parameter : parameterMap.entrySet()) {
            for (String value : parameter.getValue()) {
                queryParameters.add(parameter.getKey(), value);
            }
        }
        return queryParameters;
    }

    public static Map<String, String> getCookies(Cookie[] cookies) {
        Map<String, String> mapOfCookies = new HashMap<>();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                mapOfCookies.put(cookie.getName(), cookie.getValue());
            }
        }
        return mapOfCookies;
    }

    public static Map<String, List<String>> getHeaders(HttpServletRequest req) {
        if (req.getHeaderNames() == null) {
            return Collections.emptyMap();
        } else {
            return Collections
                    .list(req.getHeaderNames())
                    .stream()
                    .collect(Collectors.toMap(
                            Function.identity(),
                            header -> Collections.list(req.getHeaders(header))));
        }
    }

}
