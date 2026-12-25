package io.swagger.v3.oas.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.core.util.Json31;
import io.swagger.v3.oas.integration.api.OpenAPIConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ContextUtils {

    private static Logger LOGGER = LoggerFactory.getLogger(ContextUtils.class);

    // TODO implement proper clone see #2227
    public static OpenAPIConfiguration deepCopy(OpenAPIConfiguration config) {
        if (config == null) {
            return null;
        }
        try {
            // Copy a 3.1 configuration with the 3.1 mapper, so that 3.1-only fields of the
            // configured OpenAPI (info.summary, license.identifier, webhooks, type arrays) survive.
            ObjectMapper mapper = Boolean.TRUE.equals(config.isOpenAPI31()) ? Json31.mapper() : Json.mapper();
            return mapper.readValue(mapper.writeValueAsString(config), SwaggerConfiguration.class);
        } catch (Exception e) {
            LOGGER.error("Exception cloning config: " + e.getMessage(), e);
            return config;
        }
    }

}
