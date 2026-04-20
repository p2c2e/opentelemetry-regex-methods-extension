# opentelemetry-regex-methods-extension

A small OpenTelemetry Java agent extension that lets you select methods for
tracing using **regex patterns** in an external config file. Scratches the itch
left by the built-in `otel.instrumentation.methods.include` — which requires
fully-qualified, literal class + method names.

Coordinates:

```xml
<dependency>
  <groupId>io.github.p2c2e</groupId>
  <artifactId>opentelemetry-regex-methods-extension</artifactId>
  <version>0.1.0</version>
</dependency>
```

## Build

Requires JDK 21 (Zulu). A `.sdkmanrc` is provided - run `sdk env install`
then `sdk env` to pin the JDK locally.

```bash
mvn package
# produces target/opentelemetry-regex-methods-extension-0.1.0.jar
```

## Run

```bash
java \
  -javaagent:/path/to/opentelemetry-javaagent.jar \
  -Dotel.javaagent.extensions=/path/to/opentelemetry-regex-methods-extension-0.1.0.jar \
  -Dotel.instrumentation.regex-methods.config=/etc/otel/methods.rules \
  -jar myapp.jar
```

Or via env vars:

```bash
export OTEL_JAVAAGENT_EXTENSIONS=/path/to/opentelemetry-regex-methods-extension-0.1.0.jar
export OTEL_INSTRUMENTATION_REGEX_METHODS_CONFIG=/etc/otel/methods.rules
```

## Rules file

```
# Both sides are Java regex. They must match the ENTIRE string.
com\.myco\.service\..*              = .*
com\.myco\.repo\..*Repository       = (find|save|delete).*
com\.myco\.controller\..*Controller = handle.*
```

Reload by restarting the JVM.

## Disabling

```
-Dotel.instrumentation.regex-methods.enabled=false
```

## Caveats

1. **Startup cost.** Every class loaded in the JVM is matched against every
   rule. Keep class patterns anchored with a package prefix, not `.*Service`.
2. **Argument capture is built-in types only.** Arguments whose runtime type is
   a primitive wrapper (`Boolean`, `Byte`, `Short`, `Integer`, `Long`, `Float`,
   `Double`), `String`, or `Character` are recorded on the span as `arg.0`,
   `arg.1`, ... Strings are truncated to 100 characters. Non-built-in types
   (POJOs, collections, arrays of objects) are skipped to avoid unbounded
   `toString()` cost and accidental PII leakage. Parameter names are not
   captured - indices only.
3. **No interface/annotation matching.** Rules match on the declaring class
   name only.
4. **Does not replace `@WithSpan`.** The agent de-duplicates — you will not
   get double spans on methods already instrumented.
