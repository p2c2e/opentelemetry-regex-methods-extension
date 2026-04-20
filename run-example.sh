#!/usr/bin/env bash
# End-to-end demo: builds the extension, downloads the OTel Java agent,
# compiles a tiny two-class sample app, and runs it under the agent so the
# resulting spans (with arg.N attributes) print to the console.
#
# Usage: ./run-example.sh

set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
cd "$HERE"

# Must line up with the -alpha SPI version in pom.xml (<otel.agent.version>).
AGENT_VERSION="2.25.0"
AGENT_JAR="target/opentelemetry-javaagent.jar"
EXT_JAR="target/opentelemetry-regex-methods-extension-0.1.0.jar"
DEMO_SRC_DIR="examples/demo"
DEMO_BIN_DIR="target/demo-classes"
OTEL_PROPS="example-otel.properties"
RULES_FILE="examples/demo.rules"

echo "[run-example] step 1/4: mvn package"
mvn -q package

if [ ! -f "$EXT_JAR" ]; then
    echo "[run-example] ERROR: extension jar not found at $EXT_JAR after build" >&2
    exit 1
fi

echo "[run-example] step 2/4: ensure OTel agent v$AGENT_VERSION is present"
if [ ! -f "$AGENT_JAR" ]; then
    AGENT_URL="https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v${AGENT_VERSION}/opentelemetry-javaagent.jar"
    echo "[run-example]   downloading $AGENT_URL"
    if ! curl -fsSL -o "$AGENT_JAR" "$AGENT_URL"; then
        echo "[run-example] ERROR: failed to download OTel agent. Place it manually at $AGENT_JAR" >&2
        exit 1
    fi
fi

echo "[run-example] step 3/4: compile demo sources"
mkdir -p "$DEMO_BIN_DIR"
javac -d "$DEMO_BIN_DIR" "$DEMO_SRC_DIR"/*.java

echo "[run-example] step 4/4: run under -javaagent (spans go to stderr via logging exporter)"
echo "-----------------------------------------------------------------------"
# OTEL_INSTRUMENTATION_REGEX_METHODS_CONFIG is our extension's own knob; the
# agent's configuration-file only propagates SDK autoconfigure keys, so we pass
# this via the environment instead.
OTEL_INSTRUMENTATION_REGEX_METHODS_CONFIG="$RULES_FILE" \
java \
    -javaagent:"$AGENT_JAR" \
    -Dotel.javaagent.configuration-file="$OTEL_PROPS" \
    -cp "$DEMO_BIN_DIR" \
    io.github.p2c2e.demo.DemoApp
echo "-----------------------------------------------------------------------"
echo "[run-example] done. Look for 'OrderService.placeOrder', 'PaymentProcessor.charge',"
echo "              etc. in the output, each with arg.0 / arg.1 / ... attributes."
