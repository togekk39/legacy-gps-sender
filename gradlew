#!/usr/bin/env sh

# Minimal Gradle wrapper script.

APP_NAME="Gradle"
APP_BASE_NAME=$(basename "$0")

DEFAULT_JVM_OPTS=""

WRAPPER_DIR="$(dirname "$0")/gradle/wrapper"
WRAPPER_JAR="$WRAPPER_DIR/gradle-wrapper.jar"

if [ ! -f "$WRAPPER_JAR" ]; then
  WRAPPER_PROPERTIES="$WRAPPER_DIR/gradle-wrapper.properties"
  if [ ! -f "$WRAPPER_PROPERTIES" ]; then
    echo "Error: gradle-wrapper.jar not found at $WRAPPER_JAR and $WRAPPER_PROPERTIES is missing." >&2
    exit 1
  fi

  DISTRIBUTION_URL=$(grep '^distributionUrl=' "$WRAPPER_PROPERTIES" | cut -d= -f2-)
  DISTRIBUTION_URL=$(printf '%s' "$DISTRIBUTION_URL" | sed 's/\\:/:/g')

  if [ -z "$DISTRIBUTION_URL" ]; then
    echo "Error: distributionUrl not found in $WRAPPER_PROPERTIES." >&2
    exit 1
  fi

  if command -v curl >/dev/null 2>&1; then
    DOWNLOAD_CMD="curl -fsSL -o"
  elif command -v wget >/dev/null 2>&1; then
    DOWNLOAD_CMD="wget -q -O"
  else
    echo "Error: curl or wget is required to download Gradle distribution." >&2
    exit 1
  fi

  if ! command -v unzip >/dev/null 2>&1; then
    echo "Error: unzip is required to extract Gradle wrapper jar." >&2
    exit 1
  fi

  TEMP_DIR=$(mktemp -d)
  trap 'rm -rf "$TEMP_DIR"' EXIT

  if ! $DOWNLOAD_CMD "$TEMP_DIR/gradle.zip" "$DISTRIBUTION_URL"; then
    echo "Error: failed to download Gradle distribution from $DISTRIBUTION_URL." >&2
    exit 1
  fi

  if ! unzip -q "$TEMP_DIR/gradle.zip" "gradle-*/lib/plugins/gradle-wrapper-*.jar" -d "$TEMP_DIR"; then
    echo "Error: failed to extract Gradle wrapper plugin jar." >&2
    exit 1
  fi

  WRAPPER_PLUGIN_JAR=$(ls "$TEMP_DIR"/gradle-*/lib/plugins/gradle-wrapper-*.jar | head -n 1)
  if [ -z "$WRAPPER_PLUGIN_JAR" ]; then
    echo "Error: Gradle wrapper plugin jar not found in distribution." >&2
    exit 1
  fi

  if ! unzip -q "$WRAPPER_PLUGIN_JAR" "gradle-wrapper.jar" -d "$TEMP_DIR"; then
    echo "Error: failed to extract gradle-wrapper.jar from plugin jar." >&2
    exit 1
  fi

  if ! mv "$TEMP_DIR/gradle-wrapper.jar" "$WRAPPER_JAR"; then
    echo "Error: failed to install gradle-wrapper.jar to $WRAPPER_JAR." >&2
    exit 1
  fi
fi

JAVA_CMD="java"

exec "$JAVA_CMD" $DEFAULT_JVM_OPTS -jar "$WRAPPER_JAR" "$@"
