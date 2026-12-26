package io.swagger.v3.core.resolving;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverterContextImpl;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.oas.annotations.media.Schema;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/**
 * Regression test for <a href="https://github.com/swagger-api/swagger-core/issues/5459">#5459</a>:
 * oneOf union members for a sealed {@code @JsonSubTypes} + {@code @Schema(oneOf)} hierarchy must expose the
 * discriminator property narrowed to the mapping value so JSON Schema {@code oneOf} validation can distinguish them.
 */
public class Issue5459OneOfDiscriminatorTest extends SwaggerTestBase {

    private static final String DISCRIMINATOR = "kind";

    @Test
    public void oneOfMembersIncludeNarrowedDiscriminatorInOpenApi31() {
        final ModelResolver modelResolver = new ModelResolver(mapper()).openapi31(true);
        final ModelConverterContextImpl context = new ModelConverterContextImpl(modelResolver);
        context.resolve(new AnnotatedType(Vehicle.class));

        final io.swagger.v3.oas.models.media.Schema<?> car = context.getDefinedModels().get("Car");
        final io.swagger.v3.oas.models.media.Schema<?> bicycle = context.getDefinedModels().get("Bicycle");
        assertNotNull(car);
        assertNotNull(bicycle);

        assertDiscriminatorMember(car, "car");
        assertDiscriminatorMember(bicycle, "bicycle");
    }

    private static void assertDiscriminatorMember(io.swagger.v3.oas.models.media.Schema<?> member, String expectedConst) {
        assertNotNull(member.getProperties(), "member should declare properties");
        assertTrue(member.getProperties().containsKey(DISCRIMINATOR),
                "member schema must include discriminator property '" + DISCRIMINATOR + "'");
        final io.swagger.v3.oas.models.media.Schema kindSchema = member.getProperties().get(DISCRIMINATOR);
        assertEquals(kindSchema.getConst(), expectedConst,
                "discriminator should be narrowed with const for JSON Schema oneOf");
        assertNotNull(member.getRequired(), "member should declare required properties");
        assertTrue(member.getRequired().contains(DISCRIMINATOR),
                "discriminator property must be required on the member schema");
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = DISCRIMINATOR)
    @JsonSubTypes({
            @JsonSubTypes.Type(value = Car.class, name = "car"),
            @JsonSubTypes.Type(value = Bicycle.class, name = "bicycle")
    })
    @Schema(discriminatorProperty = DISCRIMINATOR, oneOf = {Car.class, Bicycle.class})
    abstract static sealed class Vehicle permits Car, Bicycle {
        public String name;
        public int wheels;
    }

    static final class Car extends Vehicle {
        public int doors;
    }

    static final class Bicycle extends Vehicle {
        public int gears;
    }
}