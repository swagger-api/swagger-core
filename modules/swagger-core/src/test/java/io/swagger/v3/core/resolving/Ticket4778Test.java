package io.swagger.v3.core.resolving;

import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.ResolvedSchema;
import io.swagger.v3.core.matchers.SerializationMatchers;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.PatternProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.SchemaProperties;
import io.swagger.v3.oas.annotations.media.SchemaProperty;
import org.testng.annotations.Test;

import java.util.Map;

public class Ticket4778Test {

    @Test(description = "@SchemaProperty.array with an object as item implementation is resolved as a flat array")
    public void testSchemaPropertyArray() {
        String expectedYaml = "Item:\n" +
                "  type: object\n" +
                "  properties:\n" +
                "    name:\n" +
                "      type: string\n" +
                "WithSchemaProperties:\n" +
                "  type: object\n" +
                "  properties:\n" +
                "    items:\n" +
                "      type: array\n" +
                "      items:\n" +
                "        $ref: \"#/components/schemas/Item\"\n" +
                "    limitedItems:\n" +
                "      maxItems: 3\n" +
                "      minItems: 1\n" +
                "      type: array\n" +
                "      description: limited items\n" +
                "      items:\n" +
                "        $ref: \"#/components/schemas/Item\"\n" +
                "    colors:\n" +
                "      type: array\n" +
                "      items:\n" +
                "        type: string\n" +
                "        description: a color\n" +
                "        enum:\n" +
                "        - RED\n" +
                "        - BLUE\n" +
                "    maps:\n" +
                "      type: array\n" +
                "      items:\n" +
                "        type: object\n" +
                "        additionalProperties:\n" +
                "          type: object\n";

        SerializationMatchers.assertEqualsToYaml(resolve(WithSchemaProperties.class, false).referencedSchemas, expectedYaml);
        SerializationMatchers.assertEqualsToYaml31(resolve(WithSchemaProperties.class, true).referencedSchemas, expectedYaml);
    }

    @Test(description = "@PatternProperty.array with an object as item implementation is resolved as a flat array")
    public void testPatternPropertyArray() {
        String expectedYaml = "Item:\n" +
                "  type: object\n" +
                "  properties:\n" +
                "    name:\n" +
                "      type: string\n" +
                "WithPatternProperty:\n" +
                "  type: object\n" +
                "  patternProperties:\n" +
                "    ^item:\n" +
                "      type: array\n" +
                "      items:\n" +
                "        $ref: \"#/components/schemas/Item\"\n";

        SerializationMatchers.assertEqualsToYaml31(resolve(WithPatternProperty.class, true).referencedSchemas, expectedYaml);
    }

    @Test(description = "an empty @Schema next to @ArraySchema does not change the resolved array")
    public void testArraySchemaWithEmptySchema() {
        String expectedYaml = "WithEmptySchema:\n" +
                "  type: object\n" +
                "  properties:\n" +
                "    colors:\n" +
                "      type: array\n" +
                "      items:\n" +
                "        type: string\n" +
                "        description: a color\n" +
                "        enum:\n" +
                "        - RED\n" +
                "        - BLUE\n";

        SerializationMatchers.assertEqualsToYaml(resolve(WithEmptySchema.class, false).referencedSchemas, expectedYaml);
        SerializationMatchers.assertEqualsToYaml31(resolve(WithEmptySchema.class, true).referencedSchemas, expectedYaml);
    }

    private static ResolvedSchema resolve(Class<?> type, boolean openapi31) {
        return ModelConverters.getInstance(openapi31).readAllAsResolvedSchema(new AnnotatedType(type));
    }

    public static class Item {
        public String name;
    }

    public enum Color {
        RED, BLUE
    }

    @SchemaProperties({
            @SchemaProperty(name = "items", array = @ArraySchema(schema = @Schema(implementation = Item.class))),
            @SchemaProperty(name = "limitedItems", array = @ArraySchema(
                    minItems = 1,
                    maxItems = 3,
                    arraySchema = @Schema(description = "limited items"),
                    schema = @Schema(implementation = Item.class))),
            @SchemaProperty(name = "colors", array = @ArraySchema(
                    schema = @Schema(implementation = Color.class, description = "a color"))),
            @SchemaProperty(name = "maps", array = @ArraySchema(schema = @Schema(implementation = Map.class)))
    })
    public static class WithSchemaProperties {
    }

    @PatternProperty(regex = "^item", array = @ArraySchema(schema = @Schema(implementation = Item.class)))
    public static class WithPatternProperty {
    }

    public static class WithEmptySchema {
        @Schema
        @ArraySchema(schema = @Schema(implementation = Color.class, description = "a color"))
        public String[] colors;
    }
}
