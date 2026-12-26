package io.swagger.v3.core.util;

import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.testng.annotations.Test;

import java.lang.annotation.Annotation;
import java.util.Locale;

import static org.testng.Assert.assertEquals;

public class ParameterStyleLocaleTest {

    @io.swagger.v3.oas.annotations.Parameter(style = ParameterStyle.SIMPLE)
    private String simple;

    @io.swagger.v3.oas.annotations.Parameter(style = ParameterStyle.PIPEDELIMITED)
    private String pipeDelimited;

    @Test
    public void testSetParameterStyleWithTurkishLocale() throws NoSuchFieldException {
        Locale defaultLocale = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr", "TR"));
            assertStyle("simple", Parameter.StyleEnum.SIMPLE);
            assertStyle("pipeDelimited", Parameter.StyleEnum.PIPEDELIMITED);
        } finally {
            Locale.setDefault(defaultLocale);
        }
    }

    private void assertStyle(String fieldName, Parameter.StyleEnum expected) throws NoSuchFieldException {
        Annotation annotation = getClass().getDeclaredField(fieldName)
                .getAnnotation(io.swagger.v3.oas.annotations.Parameter.class);
        Parameter parameter = new Parameter();
        ParameterProcessor.setParameterStyle(parameter, (io.swagger.v3.oas.annotations.Parameter) annotation);
        assertEquals(parameter.getStyle(), expected);
    }
}
