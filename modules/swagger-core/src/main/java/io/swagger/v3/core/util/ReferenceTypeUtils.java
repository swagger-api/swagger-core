package io.swagger.v3.core.util;

import com.fasterxml.jackson.databind.JavaType;
import io.swagger.v3.core.converter.AnnotatedType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public abstract class ReferenceTypeUtils {

    private static Logger LOGGER = LoggerFactory.getLogger(ReferenceTypeUtils.class);

    public static boolean _isReferenceType(JavaType jtype) {

        return Arrays.asList("com.google.common.base.Optional", "java.util.Optional")
                .contains(jtype.getRawClass().getCanonicalName()) || jtype.isReferenceType();
    }

    /**
     * Unwraps the target reported by Jackson, including non-generic references such as OptionalInt.
     * For Java and Guava optionals not recognized as references, uses the first type argument.
     *
     * @param type the annotated type to inspect
     * @return the annotated target, or null if the type is not a supported reference
     */
    public static AnnotatedType unwrapReference(AnnotatedType type) {

        if (type == null) {
            return type;
        } else if (type.getType() == null) {
            return null;
        }
        try {
            final JavaType jtype;
            if (type.getType() instanceof JavaType) {
                jtype = (JavaType) type.getType();
            } else {
                jtype = Json.mapper().constructType(type.getType());
            }

            if (_isReferenceType(jtype)) {
                AnnotatedType aType = new AnnotatedType()
                        .type(jtype.isReferenceType() ? jtype.getReferencedType() : jtype.containedType(0))
                        .name(type.getName())
                        .parent(type.getParent())
                        .jsonUnwrappedHandler(type.getJsonUnwrappedHandler())
                        .skipOverride(type.isSkipOverride())
                        .schemaProperty(type.isSchemaProperty())
                        .ctxAnnotations(type.getCtxAnnotations())
                        .resolveAsRef(type.isResolveAsRef())
                        .jsonViewAnnotation(type.getJsonViewAnnotation())
                        .skipSchemaName(type.isSkipSchemaName())
                        .skipJsonIdentity(type.isSkipJsonIdentity())
                        .components(type.getComponents())
                        .propertyName(type.getPropertyName());
                return aType;
            } else {
                return null;
            }
        } catch (Exception e) {
            LOGGER.error("Error unwrapping optional", e);
            return null;
        }
    }
}
