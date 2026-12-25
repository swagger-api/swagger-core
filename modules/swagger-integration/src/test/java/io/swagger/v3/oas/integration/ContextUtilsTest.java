package io.swagger.v3.oas.integration;

import io.swagger.v3.core.util.Json31;
import io.swagger.v3.oas.integration.api.OpenAPIConfiguration;
import io.swagger.v3.oas.models.OpenAPI;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.HashSet;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

public class ContextUtilsTest {

    private static final String OPENAPI_31 = "{\"openapi\":\"3.1.0\","
            + "\"info\":{\"title\":\"Pets\",\"version\":\"1\",\"summary\":\"A pet API\","
            + "\"license\":{\"name\":\"MIT\",\"identifier\":\"MIT\"}},"
            + "\"webhooks\":{\"newPet\":{\"post\":{\"responses\":{\"200\":{\"description\":\"OK\"}}}}},"
            + "\"components\":{\"schemas\":{\"Name\":{\"type\":[\"string\",\"null\"]}}}}";

    @Test(description = "a 3.1 configuration keeps the 3.1 fields of its OpenAPI when copied")
    public void deepCopyKeepsOpenAPI31Fields() throws Exception {
        OpenAPI openAPI = Json31.mapper().readValue(OPENAPI_31, OpenAPI.class);
        OpenAPIConfiguration config = new SwaggerConfiguration().openAPI31(true).openAPI(openAPI);

        OpenAPI copied = ContextUtils.deepCopy(config).getOpenAPI();

        assertEquals(copied.getInfo().getSummary(), "A pet API");
        assertEquals(copied.getInfo().getLicense().getIdentifier(), "MIT");
        assertNotNull(copied.getWebhooks());
        assertTrue(copied.getWebhooks().containsKey("newPet"));
        assertEquals(copied.getComponents().getSchemas().get("Name").getTypes(),
                new HashSet<>(Arrays.asList("string", "null")));
    }

    @Test(description = "a 3.0 configuration is still copied")
    public void deepCopyKeepsOpenAPI30Config() {
        OpenAPI openAPI = new OpenAPI().info(new io.swagger.v3.oas.models.info.Info().title("Pets").version("1"));
        OpenAPIConfiguration config = new SwaggerConfiguration().prettyPrint(true).openAPI(openAPI);

        OpenAPIConfiguration copied = ContextUtils.deepCopy(config);

        assertEquals(copied.getOpenAPI().getInfo().getTitle(), "Pets");
        assertTrue(copied.isPrettyPrint());
    }
}
