package io.github.p2c2e.otel.regexmethods;

import io.opentelemetry.api.trace.Span;

/**
 * Shared logic callable from {@link RegexMethodsAdvice}.
 *
 * This class is reported as a helper class by
 * {@link RegexMethodsInstrumentationModule#isHelperClass(String)}, so the agent
 * injects it into whichever classloader loaded the instrumented class.
 */
public final class RegexMethodsHelper {

    static final int MAX_STRING_LEN = 100;

    private RegexMethodsHelper() {}

    public static String spanName(String declaringType, String methodName) {
        int i = declaringType.lastIndexOf('.');
        String simple = i < 0 ? declaringType : declaringType.substring(i + 1);
        return simple + "." + methodName;
    }

    public static void captureBuiltInArgs(Span span, Object[] args) {
        if (args == null || args.length == 0) return;
        for (int i = 0; i < args.length; i++) {
            Object v = args[i];
            if (v == null) continue;
            String key = "arg." + i;
            if (v instanceof String s) {
                span.setAttribute(key, truncate(s, MAX_STRING_LEN));
            } else if (v instanceof Boolean b) {
                span.setAttribute(key, b.booleanValue());
            } else if (v instanceof Character c) {
                span.setAttribute(key, String.valueOf(c.charValue()));
            } else if (v instanceof Byte || v instanceof Short
                    || v instanceof Integer || v instanceof Long) {
                span.setAttribute(key, ((Number) v).longValue());
            } else if (v instanceof Float || v instanceof Double) {
                span.setAttribute(key, ((Number) v).doubleValue());
            }
        }
    }

    static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
