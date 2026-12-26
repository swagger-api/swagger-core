package io.swagger.v3.jaxrs2.util;

import org.testng.annotations.Test;

import javax.ws.rs.HttpMethod;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Locale;

import static org.testng.Assert.assertEquals;

public class ReaderUtilsTest {

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @HttpMethod("OPTIONS")
    private @interface CustomOptions {
    }

    @CustomOptions
    public void custom() {
    }

    @Test
    public void testExtractOperationMethodWithTurkishLocale() throws NoSuchMethodException {
        Locale defaultLocale = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr", "TR"));
            assertEquals(ReaderUtils.extractOperationMethod(getClass().getMethod("custom"), null), "options");
        } finally {
            Locale.setDefault(defaultLocale);
        }
    }
}
