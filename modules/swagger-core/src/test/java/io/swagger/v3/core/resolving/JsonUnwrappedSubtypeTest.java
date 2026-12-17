package io.swagger.v3.core.resolving;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverterContextImpl;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.core.util.Json31;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.models.media.Schema;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/**
 * A class used both as a {@code @JsonSubTypes} subtype and as a {@code @JsonUnwrapped} value keeps its
 * {@code allOf} reference to the parent, whichever usage is resolved first.
 */
public class JsonUnwrappedSubtypeTest extends SwaggerTestBase {

    @DataProvider
    public Object[][] resolutionOrders() {
        return new Object[][]{
                {false, new Class<?>[]{Step.class}},
                {false, new Class<?>[]{Transform.class, Step.class}},
                {false, new Class<?>[]{Step.class, Transform.class}},
                {true, new Class<?>[]{Step.class}},
                {true, new Class<?>[]{Transform.class, Step.class}},
                {true, new Class<?>[]{Step.class, Transform.class}},
        };
    }

    @Test(dataProvider = "resolutionOrders")
    public void subtypeKeepsAllOfWhenAlsoUnwrapped(boolean openapi31, Class<?>[] order) {
        ModelResolver modelResolver = new ModelResolver(openapi31 ? Json31.mapper() : mapper()).openapi31(openapi31);
        ModelConverterContextImpl context = new ModelConverterContextImpl(modelResolver);
        for (Class<?> type : order) {
            context.resolve(new AnnotatedType(type));
        }
        Map<String, Schema> models = context.getDefinedModels();

        Schema customAttr = models.get("CustomAttr");
        assertNotNull(customAttr);
        List<Schema> allOf = customAttr.getAllOf();
        assertNotNull(allOf, "CustomAttr lost its allOf: " + customAttr);
        assertEquals(allOf.get(0).get$ref(), "#/components/schemas/Location");
        Map<String, Schema> ownProperties = allOf.get(1).getProperties();
        assertTrue(ownProperties.containsKey("customAspect"));
        assertTrue(ownProperties.containsKey("attribute"));

        Schema transform = models.get("Transform");
        if (transform != null) {
            Map<String, Schema> properties = transform.getProperties();
            assertTrue(properties.containsKey("expression"));
            assertTrue(properties.containsKey("customAspect"));
            assertTrue(properties.containsKey("attribute"));
            assertTrue(!properties.containsKey("target"));
        }
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type", include = JsonTypeInfo.As.PROPERTY)
    @JsonSubTypes({@JsonSubTypes.Type(value = CustomAttr.class, name = "customAttr")})
    @io.swagger.v3.oas.annotations.media.Schema(discriminatorProperty = "type",
            discriminatorMapping = @DiscriminatorMapping(value = "customAttr", schema = CustomAttr.class))
    public interface Location {
    }

    // also used unwrapped, hence no type id of its own
    @JsonTypeInfo(use = JsonTypeInfo.Id.NONE)
    public static class CustomAttr implements Location {
        public String customAspect;
        public String attribute;
    }

    public static class Transform {
        public String expression;
        @JsonUnwrapped
        public CustomAttr target;
    }

    public static class Step {
        public List<Location> oldDefinitions;
    }
}
