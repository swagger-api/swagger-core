package io.swagger.v3.core.resolving;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverterContextImpl;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.oas.models.media.Schema;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

/**
 * A subtype registered via {@code @JsonSubTypes} with {@code JsonTypeInfo.Id.NAME} and {@code As.PROPERTY},
 * {@code As.EXISTING_PROPERTY} or (on a class) {@code As.EXTERNAL_PROPERTY} can only ever carry its own type name
 * in the type id property, so its schema should pin that value (single-entry enum, or const in OAS 3.1).
 */
public class JsonSubTypesDiscriminatorValueTest extends SwaggerTestBase {

    @DataProvider
    public Object[][] parents() {
        return new Object[][]{
                {Vehicle.class, Car.class, Bike.class, false},
                {Vehicle.class, Car.class, Bike.class, true},
                {AbstractVehicle.class, AbstractCar.class, AbstractBike.class, false},
                {AbstractVehicle.class, AbstractCar.class, AbstractBike.class, true},
                {ExistingPropertyVehicle.class, ExistingPropertyCar.class, ExistingPropertyBike.class, false},
                {ExistingPropertyVehicle.class, ExistingPropertyCar.class, ExistingPropertyBike.class, true},
                {AbstractExistingPropertyVehicle.class, AbstractExistingPropertyCar.class, AbstractExistingPropertyBike.class, false},
                {AbstractExistingPropertyVehicle.class, AbstractExistingPropertyCar.class, AbstractExistingPropertyBike.class, true},
                {ExternalPropertyVehicle.class, ExternalPropertyCar.class, ExternalPropertyBike.class, false},
                {ExternalPropertyVehicle.class, ExternalPropertyCar.class, ExternalPropertyBike.class, true},
        };
    }

    /**
     * On a class, Jackson treats {@code As.EXTERNAL_PROPERTY} as {@code As.PROPERTY}: the type id is written into
     * the bean itself, which is why it is covered by the schema tests above.
     */
    @Test
    public void externalPropertyOnClassWritesTypeIdIntoBean() throws Exception {
        ExternalPropertyCar car = new ExternalPropertyCar();
        car.brand = "x";

        String json = mapper().writeValueAsString(car);

        assertEquals(json, "{\"type\":\"car\",\"brand\":\"x\",\"doors\":0}");
    }

    @Test(dataProvider = "parents")
    public void subtypeSchemaPinsTypeIdValue(Class<?> parent, Class<?> car, Class<?> bike, boolean openapi31) {
        Map<String, Schema> models = resolve(parent, openapi31);

        assertTypeIdPinned(models, car.getSimpleName(), "car");
        assertTypeIdPinned(models, bike.getSimpleName(), "bike");
    }

    @Test(dataProvider = "parents")
    public void subtypeSchemaRequiresTypeId(Class<?> parent, Class<?> car, Class<?> bike, boolean openapi31) {
        Map<String, Schema> models = resolve(parent, openapi31);

        for (Class<?> subtype : new Class<?>[]{car, bike}) {
            assertTrue(isRequired(models, getSubtype(models, subtype.getSimpleName()), "type", new HashSet<>()),
                    "'type' should be required on subtype " + subtype.getSimpleName());
        }
    }

    @Test(dataProvider = "parents")
    public void noCircularCompositionReferences(Class<?> parent, Class<?> car, Class<?> bike, boolean openapi31) {
        Map<String, Schema> models = resolve(parent, openapi31);

        for (String name : models.keySet()) {
            assertNoCycle(models, name, new ArrayDeque<>());
        }
    }

    private static Map<String, Schema> resolve(Class<?> parent, boolean openapi31) {
        ModelResolver modelResolver = new ModelResolver(mapper());
        modelResolver.setOpenapi31(openapi31);
        ModelConverterContextImpl context = new ModelConverterContextImpl(modelResolver);
        context.resolve(new AnnotatedType(parent));
        return context.getDefinedModels();
    }

    private static Schema getSubtype(Map<String, Schema> models, String subtypeName) {
        Schema subtype = models.get(subtypeName);
        assertNotNull(subtype, "Subtype schema missing: " + subtypeName + ", defined: " + models.keySet());
        return subtype;
    }

    /**
     * Required either on the schema itself, on an inline allOf item, or inherited from an allOf $ref
     * (JSON Schema semantics: all allOf constraints apply).
     */
    private static boolean isRequired(Map<String, Schema> models, Schema schema, String name, Set<String> visited) {
        if (schema.getRequired() != null && schema.getRequired().contains(name)) {
            return true;
        }
        if (schema.getAllOf() == null) {
            return false;
        }
        for (Object o : schema.getAllOf()) {
            Schema part = (Schema) o;
            if (part.get$ref() == null) {
                if (isRequired(models, part, name, visited)) {
                    return true;
                }
            } else {
                String refName = refName(part.get$ref());
                if (visited.add(refName) && models.containsKey(refName)
                        && isRequired(models, models.get(refName), name, visited)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Fails if following allOf / oneOf / anyOf $refs from the given model leads back to a model on the path. */
    private static void assertNoCycle(Map<String, Schema> models, String name, Deque<String> path) {
        if (path.contains(name)) {
            List<String> cycle = new ArrayList<>(path);
            Collections.reverse(cycle);
            cycle.add(name);
            fail("Circular composition reference: " + String.join(" -> ", cycle));
        }
        Schema schema = models.get(name);
        if (schema == null) {
            return;
        }
        path.push(name);
        for (List<?> composition : Arrays.asList(schema.getAllOf(), schema.getOneOf(), schema.getAnyOf())) {
            if (composition == null) {
                continue;
            }
            for (Object o : composition) {
                String ref = ((Schema) o).get$ref();
                if (ref != null) {
                    assertNoCycle(models, refName(ref), path);
                }
            }
        }
        path.pop();
    }

    private static String refName(String ref) {
        return ref.substring(ref.lastIndexOf('/') + 1);
    }

    private static void assertTypeIdPinned(Map<String, Schema> models, String subtypeName, String expected) {
        Schema subtype = getSubtype(models, subtypeName);

        Schema typeProp = findProperty(subtype, "type");
        assertNotNull(typeProp, "No 'type' property on subtype " + subtypeName);

        List<Object> allowed = typeProp.getConst() != null
                ? Collections.singletonList(typeProp.getConst())
                : typeProp.getEnum();
        if (allowed == null) {
            fail("'type' on " + subtypeName + " has neither enum nor const");
        }
        assertEquals(new ArrayList<>(allowed), Collections.singletonList(expected),
                "'type' on " + subtypeName + " should be pinned to its @JsonSubTypes name");
    }

    /** Looks in the subtype's own properties and in inline (non-$ref) allOf items. */
    private static Schema findProperty(Schema schema, String name) {
        if (schema.getProperties() != null && schema.getProperties().containsKey(name)) {
            return (Schema) schema.getProperties().get(name);
        }
        if (schema.getAllOf() != null) {
            for (Object o : schema.getAllOf()) {
                Schema part = (Schema) o;
                if (part.get$ref() == null && part.getProperties() != null && part.getProperties().containsKey(name)) {
                    return (Schema) part.getProperties().get(name);
                }
            }
        }
        return null;
    }

    // --- interface parent ---

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = Car.class, name = "car"),
            @JsonSubTypes.Type(value = Bike.class, name = "bike")
    })
    public interface Vehicle {
    }

    public static class Car implements Vehicle {
        public String brand;
        public int doors;
    }

    public static class Bike implements Vehicle {
        public boolean electric;
        public int gears;
    }

    // --- abstract class parent ---

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = AbstractCar.class, name = "car"),
            @JsonSubTypes.Type(value = AbstractBike.class, name = "bike")
    })
    public abstract static class AbstractVehicle {
    }

    public static class AbstractCar extends AbstractVehicle {
        public String brand;
        public int doors;
    }

    public static class AbstractBike extends AbstractVehicle {
        public boolean electric;
        public int gears;
    }

    // --- EXISTING_PROPERTY, type id property declared on the parent (interface) ---

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = ExistingPropertyCar.class, name = "car"),
            @JsonSubTypes.Type(value = ExistingPropertyBike.class, name = "bike")
    })
    public interface ExistingPropertyVehicle {
        String getType();
    }

    public static class ExistingPropertyCar implements ExistingPropertyVehicle {
        public String brand;
        public int doors;

        @Override
        public String getType() {
            return "car";
        }
    }

    public static class ExistingPropertyBike implements ExistingPropertyVehicle {
        public boolean electric;
        public int gears;

        @Override
        public String getType() {
            return "bike";
        }
    }

    // --- EXISTING_PROPERTY, type id property declared only on the subtypes (abstract class) ---

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = AbstractExistingPropertyCar.class, name = "car"),
            @JsonSubTypes.Type(value = AbstractExistingPropertyBike.class, name = "bike")
    })
    public abstract static class AbstractExistingPropertyVehicle {
    }

    public static class AbstractExistingPropertyCar extends AbstractExistingPropertyVehicle {
        public String brand;
        public int doors;

        public String getType() {
            return "car";
        }
    }

    public static class AbstractExistingPropertyBike extends AbstractExistingPropertyVehicle {
        public boolean electric;
        public int gears;

        public String getType() {
            return "bike";
        }
    }

    // --- EXTERNAL_PROPERTY on a class (Jackson falls back to PROPERTY) ---

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXTERNAL_PROPERTY, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = ExternalPropertyCar.class, name = "car"),
            @JsonSubTypes.Type(value = ExternalPropertyBike.class, name = "bike")
    })
    public abstract static class ExternalPropertyVehicle {
    }

    public static class ExternalPropertyCar extends ExternalPropertyVehicle {
        public String brand;
        public int doors;
    }

    public static class ExternalPropertyBike extends ExternalPropertyVehicle {
        public boolean electric;
        public int gears;
    }
}
