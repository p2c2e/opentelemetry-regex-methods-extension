package io.github.p2c2e.otel.regexmethods;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.AttributeType;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.StatusCode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class RegexMethodsHelperTest {

    @Test
    void spanName_usesSimpleClassName() {
        assertEquals("OrderService.place", RegexMethodsHelper.spanName("com.myco.service.OrderService", "place"));
    }

    @Test
    void spanName_handlesDefaultPackage() {
        assertEquals("Widget.ship", RegexMethodsHelper.spanName("Widget", "ship"));
    }

    @Test
    void spanName_keepsNestedClassDollarSuffix() {
        // The helper only splits on '.', so Outer$Inner stays as-is in the simple name.
        assertEquals("Outer$Inner.run", RegexMethodsHelper.spanName("com.myco.Outer$Inner", "run"));
    }

    @Test
    void spanName_singleSegmentPackage() {
        assertEquals("Foo.bar", RegexMethodsHelper.spanName("pkg.Foo", "bar"));
    }

    @Test
    void captureBuiltInArgs_nullAndEmptyAreNoOp() {
        RecordingSpan s1 = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(s1, null);
        assertTrue(s1.attrs.isEmpty());

        RecordingSpan s2 = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(s2, new Object[0]);
        assertTrue(s2.attrs.isEmpty());
    }

    @Test
    void captureBuiltInArgs_stringGoesToStringAttribute() {
        RecordingSpan span = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(span, new Object[]{"hello"});
        assertEquals(AttributeType.STRING, span.types.get("arg.0"));
        assertEquals("hello", span.attrs.get("arg.0"));
    }

    @Test
    void captureBuiltInArgs_booleanGoesToBooleanAttribute() {
        RecordingSpan span = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(span, new Object[]{Boolean.TRUE});
        assertEquals(AttributeType.BOOLEAN, span.types.get("arg.0"));
        assertEquals(Boolean.TRUE, span.attrs.get("arg.0"));
    }

    @Test
    void captureBuiltInArgs_characterBecomesSingleCharString() {
        RecordingSpan span = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(span, new Object[]{'Z'});
        assertEquals(AttributeType.STRING, span.types.get("arg.0"));
        assertEquals("Z", span.attrs.get("arg.0"));
    }

    @Test
    void captureBuiltInArgs_integralTypesWidenToLong() {
        RecordingSpan span = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(span, new Object[]{
                (byte) 1, (short) 2, 3, 4L
        });
        for (int i = 0; i < 4; i++) {
            assertEquals(AttributeType.LONG, span.types.get("arg." + i), "index " + i);
            assertInstanceOf(Long.class, span.attrs.get("arg." + i), "index " + i);
        }
        assertEquals(1L, span.attrs.get("arg.0"));
        assertEquals(2L, span.attrs.get("arg.1"));
        assertEquals(3L, span.attrs.get("arg.2"));
        assertEquals(4L, span.attrs.get("arg.3"));
    }

    @Test
    void captureBuiltInArgs_floatingTypesWidenToDouble() {
        RecordingSpan span = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(span, new Object[]{1.5f, 2.5d});
        assertEquals(AttributeType.DOUBLE, span.types.get("arg.0"));
        assertEquals(AttributeType.DOUBLE, span.types.get("arg.1"));
        assertEquals(1.5d, ((Double) span.attrs.get("arg.0")).doubleValue(), 1e-6);
        assertEquals(2.5d, ((Double) span.attrs.get("arg.1")).doubleValue(), 1e-6);
    }

    @Test
    void captureBuiltInArgs_longStringTruncatedToExactly100Chars() {
        String s = "x".repeat(250);
        RecordingSpan span = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(span, new Object[]{s});
        String captured = (String) span.attrs.get("arg.0");
        assertEquals(100, captured.length());
        assertEquals("x".repeat(100), captured);
    }

    @Test
    void captureBuiltInArgs_exactly100CharStringIsUnchanged() {
        String s = "y".repeat(100);
        RecordingSpan span = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(span, new Object[]{s});
        assertEquals(s, span.attrs.get("arg.0"));
    }

    @Test
    void captureBuiltInArgs_nullElementSkippedNeighborsCaptured() {
        RecordingSpan span = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(span, new Object[]{"a", null, 7});
        assertEquals("a", span.attrs.get("arg.0"));
        assertFalse(span.attrs.containsKey("arg.1"));
        assertEquals(7L, span.attrs.get("arg.2"));
    }

    @Test
    void captureBuiltInArgs_nonBuiltInSkipped() {
        RecordingSpan span = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(span, new Object[]{
                new Object(), List.of(1, 2), new int[]{1, 2}
        });
        assertTrue(span.attrs.isEmpty(), "non-built-in values must not be captured");
    }

    @Test
    void captureBuiltInArgs_mixedArrayPreservesIndices() {
        RecordingSpan span = new RecordingSpan();
        RegexMethodsHelper.captureBuiltInArgs(span, new Object[]{
                "first",          // 0
                new Object(),     // 1  skipped
                42,               // 2
                null,             // 3  skipped
                true,             // 4
                3.14d             // 5
        });
        assertEquals("first", span.attrs.get("arg.0"));
        assertFalse(span.attrs.containsKey("arg.1"));
        assertEquals(42L, span.attrs.get("arg.2"));
        assertFalse(span.attrs.containsKey("arg.3"));
        assertEquals(Boolean.TRUE, span.attrs.get("arg.4"));
        assertEquals(3.14d, ((Double) span.attrs.get("arg.5")).doubleValue(), 1e-9);
    }

    /** Minimal Span implementation that records setAttribute calls. Default primitive
     *  setAttribute overloads forward to the AttributeKey-based method, so recording
     *  only that one covers all paths used by captureBuiltInArgs. */
    private static final class RecordingSpan implements Span {
        final Map<String, Object> attrs = new LinkedHashMap<>();
        final Map<String, AttributeType> types = new LinkedHashMap<>();

        @Override
        public <T> Span setAttribute(AttributeKey<T> key, T value) {
            attrs.put(key.getKey(), value);
            types.put(key.getKey(), key.getType());
            return this;
        }

        @Override public Span addEvent(String name, Attributes attributes) { return this; }
        @Override public Span addEvent(String name, Attributes attributes, long ts, TimeUnit unit) { return this; }
        @Override public Span setStatus(StatusCode statusCode, String description) { return this; }
        @Override public Span recordException(Throwable exception, Attributes additional) { return this; }
        @Override public Span updateName(String name) { return this; }
        @Override public void end() {}
        @Override public void end(long timestamp, TimeUnit unit) {}
        @Override public SpanContext getSpanContext() { return SpanContext.getInvalid(); }
        @Override public boolean isRecording() { return true; }
    }
}
