package io.github.p2c2e.otel.regexmethods;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import net.bytebuddy.asm.Advice;

/**
 * ByteBuddy advice inlined into each matched method.
 *
 * Per the OTel Java agent contributing guide, advice classes:
 *  - MUST NOT reference anything from an outer class,
 *  - SHOULD contain only @Advice-annotated methods (no helper methods).
 *
 * Any shared logic belongs in a separate helper class (see {@link RegexMethodsHelper}).
 */
public final class RegexMethodsAdvice {

    private RegexMethodsAdvice() {}

    @Advice.OnMethodEnter(suppress = Throwable.class)
    public static void onEnter(
            @Advice.Origin("#t") String declaringType,
            @Advice.Origin("#m") String methodName,
            @Advice.AllArguments Object[] methodArgs,
            @Advice.Local("otelSpan") Span span,
            @Advice.Local("otelScope") Scope scope) {

        Tracer tracer = GlobalOpenTelemetry.getTracer("regex-methods");
        String spanName = RegexMethodsHelper.spanName(declaringType, methodName);
        span = tracer.spanBuilder(spanName)
                .setSpanKind(SpanKind.INTERNAL)
                .startSpan();
        RegexMethodsHelper.captureBuiltInArgs(span, methodArgs);
        scope = span.makeCurrent();
    }

    @Advice.OnMethodExit(suppress = Throwable.class, onThrowable = Throwable.class)
    public static void onExit(
            @Advice.Thrown Throwable thrown,
            @Advice.Local("otelSpan") Span span,
            @Advice.Local("otelScope") Scope scope) {
        if (scope == null) return;
        try {
            if (thrown != null) {
                span.setStatus(StatusCode.ERROR, thrown.getClass().getSimpleName());
                span.recordException(thrown);
            }
        } finally {
            scope.close();
            span.end();
        }
    }
}
