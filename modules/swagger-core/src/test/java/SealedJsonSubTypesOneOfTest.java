import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverterContextImpl;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.annotations.media.Schema;
import org.testng.annotations.Test;

import java.util.Map;

import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

public class SealedJsonSubTypesOneOfTest {

    @Test
    public void sealedParentKeepsItsOwnProperties() {
        ModelConverterContextImpl context =
                new ModelConverterContextImpl(new ModelResolver(Json.mapper()));
        context.resolve(new AnnotatedType(Vehicle.class));
        Map<String, io.swagger.v3.oas.models.media.Schema> models = context.getDefinedModels();
        System.out.println(Json.pretty(models));

        io.swagger.v3.oas.models.media.Schema<?> vehicle = models.get("Vehicle");
        assertNotNull(vehicle.getProperties(), "Vehicle has no properties");
        assertTrue(vehicle.getProperties().containsKey("name"));
        assertTrue(vehicle.getProperties().containsKey("wheels"));
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
    @JsonSubTypes({
        @JsonSubTypes.Type(value = Car.class, name = "car"),
        @JsonSubTypes.Type(value = Bicycle.class, name = "bicycle")
    })
    @Schema(discriminatorProperty = "kind", oneOf = {Car.class, Bicycle.class})
    public static abstract sealed class Vehicle permits Car, Bicycle {
        public String name;
        public int wheels;
    }

    public static final class Car extends Vehicle {
        public int doors;
    }

    public static final class Bicycle extends Vehicle {
        public int gears;
    }
}