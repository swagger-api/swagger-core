package io.swagger.v3.core.util;

import io.swagger.v3.oas.models.Components;
import org.testng.annotations.Test;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.testng.Assert.assertNull;

public class ParameterProcessorTest {

    static class InternalModel {
        public String token;
    }

    static class Resource {
        public void operation(@io.swagger.v3.oas.annotations.Parameter(hidden = true) InternalModel model) {
        }
    }

    @Test(description = "a hidden parameter does not register its type in components")
    public void hiddenParameterIsNotResolved() throws Exception {
        Method method = Resource.class.getMethod("operation", InternalModel.class);
        List<Annotation> annotations = Arrays.asList(method.getParameterAnnotations()[0]);
        Components components = new Components();

        assertNull(ParameterProcessor.applyAnnotations(null, InternalModel.class, annotations, components,
                new String[0], new String[0], null));
        assertNull(components.getSchemas());
    }
}
