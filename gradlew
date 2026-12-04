#!/usr/bin/env sh
set -eu

DIR="$(CDPATH="" cd -- "$(dirname -- "$0")" && pwd)"
APP_BASE_NAME="gradlew"

GRADLE_OPTS="${GRADLE_OPTS:-}"
if [ -n "${JAVA_OPTS:-}" ]; then
    GRADLE_OPTS="$GRADLE_OPTS $JAVA_OPTS"
fi

if [ -n "${JAVA_HOME:-}" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
else
    JAVACMD="java"
fi

exec "$JAVACMD" $GRADLE_OPTS \
    -classpath "$DIR/gradle/wrapper/gradle-wrapper.jar" \
    org.gradle.wrapper.GradleWrapperMain \
    "$@"
