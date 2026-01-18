#!/usr/bin/env sh

# Minimal Gradle wrapper script.

APP_NAME="Gradle"
APP_BASE_NAME=$(basename "$0")

DEFAULT_JVM_OPTS=""

WRAPPER_DIR="$(dirname "$0")/gradle/wrapper"
WRAPPER_JAR="$WRAPPER_DIR/gradle-wrapper.jar"

if [ ! -f "$WRAPPER_JAR" ]; then
  echo "Error: gradle-wrapper.jar not found at $WRAPPER_JAR" >&2
  exit 1
fi

JAVA_CMD="java"

exec "$JAVA_CMD" $DEFAULT_JVM_OPTS -jar "$WRAPPER_JAR" "$@"
