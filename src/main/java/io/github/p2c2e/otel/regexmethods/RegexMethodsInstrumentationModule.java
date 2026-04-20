package io.github.p2c2e.otel.regexmethods;

import com.google.auto.service.AutoService;
import io.opentelemetry.javaagent.extension.instrumentation.InstrumentationModule;
import io.opentelemetry.javaagent.extension.instrumentation.TypeInstrumentation;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Agent entry point. The agent discovers this class via the
 * META-INF/services/io.opentelemetry.javaagent.extension.instrumentation.InstrumentationModule
 * file (written for us by @AutoService).
 *
 * The name "regex-methods" is how users can disable this module:
 *   -Dotel.instrumentation.regex-methods.enabled=false
 */
@AutoService(InstrumentationModule.class)
public final class RegexMethodsInstrumentationModule extends InstrumentationModule {

    public RegexMethodsInstrumentationModule() {
        super("regex-methods");
    }

    @Override
    public List<TypeInstrumentation> typeInstrumentations() {
        return Collections.singletonList(new RegexMethodsTypeInstrumentation());
    }

    /**
     * Helper classes we inject need to be visible from the instrumented class's
     * classloader. The agent handles this automatically for classes referenced
     * from Advice, but listing them explicitly avoids muzzle surprises.
     */
    @Override
    public boolean isHelperClass(String className) {
        return className.startsWith("io.github.p2c2e.otel.regexmethods.");
    }

    /**
     * Without the muzzle codegen plugin (not run in this Maven build), the agent
     * cannot discover helper classes referenced from advice by scanning bytecode.
     * Declare them explicitly so they get injected into the instrumented class's
     * classloader.
     */
    @Override
    public List<String> getAdditionalHelperClassNames() {
        return Arrays.asList(
                "io.github.p2c2e.otel.regexmethods.RegexMethodsHelper");
    }
}
