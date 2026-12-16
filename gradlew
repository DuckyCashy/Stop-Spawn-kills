#!/bin/sh
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
WRAPPER_URL="https://raw.githubusercontent.com/gradle/gradle/v9.2.1/gradle/wrapper/gradle-wrapper.jar"
WRAPPER_SHA256="423cb469ccc0ecc31f0e4e1c309976198ccb734cdcbb7029d4bda0f18f57e8d9"

mkdir -p "$APP_HOME/gradle/wrapper"
if [ ! -f "$WRAPPER_JAR" ]; then
    echo "Gradle Wrapper JAR is missing. Downloading official Gradle 9.2.1 wrapper..."
    if command -v curl >/dev/null 2>&1; then
        curl -fsSL "$WRAPPER_URL" -o "$WRAPPER_JAR" || exit 1
    elif command -v wget >/dev/null 2>&1; then
        wget -q "$WRAPPER_URL" -O "$WRAPPER_JAR" || exit 1
    else
        echo "ERROR: curl or wget is required to download the Gradle Wrapper."
        exit 1
    fi
fi

if command -v sha256sum >/dev/null 2>&1; then
    ACTUAL=$(sha256sum "$WRAPPER_JAR" | cut -d ' ' -f 1)
elif command -v shasum >/dev/null 2>&1; then
    ACTUAL=$(shasum -a 256 "$WRAPPER_JAR" | cut -d ' ' -f 1)
else
    echo "ERROR: sha256sum or shasum is required to verify the Gradle Wrapper."
    exit 1
fi

if [ "$ACTUAL" != "$WRAPPER_SHA256" ]; then
    rm -f "$WRAPPER_JAR"
    echo "ERROR: Gradle Wrapper checksum verification failed."
    exit 1
fi

if [ -n "$JAVA_HOME" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
else
    JAVACMD=java
fi
exec "$JAVACMD" -classpath "$WRAPPER_JAR" org.gradle.wrapper.GradleWrapperMain "$@"
