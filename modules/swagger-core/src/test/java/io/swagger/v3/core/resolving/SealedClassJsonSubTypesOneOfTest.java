package io.swagger.v3.core.resolving;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverterContextImpl;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.annotations.media.Schema;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/**
 * A sealed parent with {@code @Schema(oneOf)} keeps the properties it declares itself, no matter whether it also declares
 * its subtypes with {@code @JsonSubTypes}.
 */
public class SealedClassJsonSubTypesOneOfTest {

    @Test
    public void sealedParentWithJsonSubTypesAndSchemaOneOfKeepsItsProperties() {
        final io.swagger.v3.oas.models.media.Schema<?> parent = resolve(Vehicle.class, "Vehicle");

        assertNotNull(parent.getProperties(), "Vehicle should still have properties");
        assertTrue(parent.getProperties().containsKey("name"), "Vehicle must keep 'name'");
        assertTrue(parent.getProperties().containsKey("wheels"), "Vehicle must keep 'wheels'");
        assertEquals(parent.getOneOf().size(), 2, "the configured oneOf is honored");
    }

    @Test
    public void sealedParentWithoutJsonSubTypesAndWithSchemaOneOfKeepsItsProperties() {
        final io.swagger.v3.oas.models.media.Schema<?> parent = resolve(Shape.class, "Shape");

        assertNotNull(parent.getProperties(), "Shape should still have properties");
        assertTrue(parent.getProperties().containsKey("id"), "Shape must keep 'id'");
        assertTrue(parent.getProperties().containsKey("label"), "Shape must keep 'label'");
        assertEquals(parent.getOneOf().size(), 2, "the configured oneOf is honored");
    }

    private static io.swagger.v3.oas.models.media.Schema<?> resolve(Class<?> type, String name) {
        final ModelResolver modelResolver = new ModelResolver(Json.mapper());
        final ModelConverterContextImpl context = new ModelConverterContextImpl(modelResolver);
        context.resolve(new AnnotatedType(type));
        final io.swagger.v3.oas.models.media.Schema<?> schema = context.getDefinedModels().get(name);
        assertNotNull(schema, name + " model should exist");
        return schema;
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = Car.class, name = "car"),
            @JsonSubTypes.Type(value = Bicycle.class, name = "bicycle")
    })
    @Schema(discriminatorProperty = "kind", oneOf = {Car.class, Bicycle.class})
    abstract static sealed class Vehicle permits Car, Bicycle {
        public String name;
        public int wheels;
    }

    static final class Car extends Vehicle {
        public int doors;
    }

    static final class Bicycle extends Vehicle {
        public boolean electric;
    }

    @Schema(oneOf = {Circle.class, Square.class})
    abstract static sealed class Shape permits Circle, Square {
        public String id;
        public String label;
    }

    static final class Circle extends Shape {
        public double radius;
    }

    static final class Square extends Shape {
        public double side;
    }
}
