package io.swagger.v3.core.converting;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.ResolvedSchema;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.core.util.Json31;
import io.swagger.v3.oas.annotations.media.Schema;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

public class Issue4688Test {

    enum MyEnum { A, B, C }

    static class PojoUsingAllowableValues {
        @Schema(allowableValues = {"A", "B"})
        public MyEnum enumField;
    }

    static class PojoWithoutAllowableValues {
        public MyEnum enumField;
    }

    @AfterMethod
    public void reset() {
        ModelResolver.enumsAsRef = false;
    }

    @Test
    public void allowableValuesReplaceEnumRefInOpenApi31() {
        ModelResolver.enumsAsRef = true;
        ResolvedSchema resolved = ModelConverters.getInstance(true).readAllAsResolvedSchema(PojoUsingAllowableValues.class);
        io.swagger.v3.oas.models.media.Schema<?> property =
                (io.swagger.v3.oas.models.media.Schema<?>) resolved.schema.getProperties().get("enumField");
        assertNull(property.get$ref(), Json31.pretty(resolved.schema));
        assertEquals(property.getTypes(), java.util.Collections.singleton("string"));
        assertEquals(property.getEnum(), java.util.Arrays.asList("A", "B"));
    }

    @Test
    public void enumRefWithoutAllowableValuesIsKeptInOpenApi31() {
        ModelResolver.enumsAsRef = true;
        ResolvedSchema resolved = ModelConverters.getInstance(true).readAllAsResolvedSchema(PojoWithoutAllowableValues.class);
        io.swagger.v3.oas.models.media.Schema<?> property =
                (io.swagger.v3.oas.models.media.Schema<?>) resolved.schema.getProperties().get("enumField");
        assertEquals(property.get$ref(), "#/components/schemas/MyEnum");
    }
}
