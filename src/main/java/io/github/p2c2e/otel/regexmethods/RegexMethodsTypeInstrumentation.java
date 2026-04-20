package io.github.p2c2e.otel.regexmethods;

import static net.bytebuddy.matcher.ElementMatchers.isConstructor;
import static net.bytebuddy.matcher.ElementMatchers.isSynthetic;
import static net.bytebuddy.matcher.ElementMatchers.isTypeInitializer;
import static net.bytebuddy.matcher.ElementMatchers.none;
import static net.bytebuddy.matcher.ElementMatchers.not;

import io.github.p2c2e.otel.regexmethods.RuleLoader.Rule;
import io.opentelemetry.javaagent.extension.instrumentation.TypeInstrumentation;
import io.opentelemetry.javaagent.extension.instrumentation.TypeTransformer;
import java.util.List;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.matcher.ElementMatcher;

final class RegexMethodsTypeInstrumentation implements TypeInstrumentation {

    // Loaded once at agent startup.
    private static final List<Rule> RULES = RuleLoader.load();

    @Override
    public ElementMatcher<TypeDescription> typeMatcher() {
        if (RULES.isEmpty()) {
            return none();
        }
        return target -> {
            String fqcn = target.getName();
            for (Rule r : RULES) {
                if (r.classPattern.matcher(fqcn).matches()) {
                    return true;
                }
            }
            return false;
        };
    }

    @Override
    public void transform(TypeTransformer transformer) {
        if (RULES.isEmpty()) return;

        ElementMatcher<MethodDescription> methodMatcher =
                not(isConstructor())
                        .and(not(isTypeInitializer()))
                        .and(not(isSynthetic()))
                        .and(target -> {
                            String declaring = target.getDeclaringType().asErasure().getName();
                            String name = target.getName();
                            for (Rule r : RULES) {
                                if (r.classPattern.matcher(declaring).matches()
                                        && r.methodPattern.matcher(name).matches()) {
                                    return true;
                                }
                            }
                            return false;
                        });

        // Reference the advice class by fully-qualified name.
        transformer.applyAdviceToMethod(
                methodMatcher,
                RegexMethodsAdvice.class.getName());
    }
}
