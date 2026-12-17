package io.swagger.v3.core.resolving;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.core.converter.ModelConverterContextImpl;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.oas.models.media.Schema;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import static io.swagger.v3.core.resolving.SwaggerTestBase.mapper;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/**
 * A subtype that is also the declared type of a property of another subtype is resolved again while the
 * subtypes of its parent are being resolved. That nested resolution must not replace the composed subtype
 * schema (with its allOf reference to the parent) by a plain one, not even temporarily: converters further
 * up the chain (e.g. springdoc's PolymorphicModelConverter, springdoc-openapi#3456) read the defined models
 * while the resolution is still in progress.
 */
public class NestedSubtypeReferenceTest {

    @Test
    public void testNestedSubtypeReferenceKeepsCompositionOpenApi30() {
        assertCompositionNeverLost(false);
    }

    @Test
    public void testNestedSubtypeReferenceKeepsCompositionOpenApi31() {
        assertCompositionNeverLost(true);
    }

    private void assertCompositionNeverLost(boolean openapi31) {
        final ModelResolver modelResolver = new ModelResolver(mapper());
        modelResolver.setOpenapi31(openapi31);
        final CompositionWatcher watcher = new CompositionWatcher();
        final ModelConverterContextImpl context = new ModelConverterContextImpl(Arrays.asList(watcher, modelResolver));

        context.resolve(new AnnotatedType(Condition.class));

        assertTrue(watcher.lost.isEmpty(),
                "composed subtype schemas were replaced by plain ones during resolution: " + watcher.lost);
        final Schema constE = context.getDefinedModels().get("ConstE");
        assertNotNull(constE, "ConstE schema should be defined");
        assertNotNull(constE.getAllOf(), "ConstE must keep its allOf reference to Expr, but was: " + constE);
    }

    /**
     * Records every defined model that had an allOf after some resolve call and lost it after a later one.
     */
    static class CompositionWatcher implements ModelConverter {
        final Set<String> composed = new HashSet<>();
        final List<String> lost = new ArrayList<>();

        @Override
        public Schema resolve(AnnotatedType type, ModelConverterContext context, Iterator<ModelConverter> chain) {
            final Schema result = chain.hasNext() ? chain.next().resolve(type, context, chain) : null;
            context.getDefinedModels().forEach((name, model) -> {
                if (model.getAllOf() != null && !model.getAllOf().isEmpty()) {
                    composed.add(name);
                } else if (composed.contains(name) && !lost.contains(name)) {
                    lost.add(name);
                }
            });
            return result;
        }
    }

    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
    @JsonSubTypes({
            @JsonSubTypes.Type(name = "const", value = ConstE.class),
            @JsonSubTypes.Type(name = "eq", value = EqE.class),
            @JsonSubTypes.Type(name = "map", value = MapE.class)})
    interface Expr {
    }

    static class ConstE implements Expr {
        public Object value;
    }

    static class EqE implements Expr {
        public Expr left;
        public Expr right;
    }

    // a subtype used directly as the type of a property of another subtype
    static class MapE implements Expr {
        public ConstE mapping;
    }

    static class Condition {
        public Expr inputProvider;
    }
}
