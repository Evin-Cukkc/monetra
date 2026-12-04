#!/bin/sh
# Minimal Gradle wrapper launcher. If gradle-wrapper.jar is missing it is downloaded once
# from the official Gradle repository (needs curl/wget + internet on first run).
APP_HOME=$(cd "$(dirname "$0")" && pwd -P)
JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ ! -f "$JAR" ]; then
  URL="https://raw.githubusercontent.com/gradle/gradle/v8.9.0/gradle/wrapper/gradle-wrapper.jar"
  echo "Downloading gradle-wrapper.jar ..."
  if command -v curl >/dev/null 2>&1; then curl -fsSL "$URL" -o "$JAR"
  elif command -v wget >/dev/null 2>&1; then wget -q "$URL" -O "$JAR"
  else echo "Install curl/wget or run: gradle wrapper --gradle-version 8.9"; exit 1; fi
fi
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then JAVACMD="$JAVA_HOME/bin/java"; else JAVACMD=java; fi
exec "$JAVACMD" -Xmx64m -Xms64m -classpath "$JAR" org.gradle.wrapper.GradleWrapperMain "$@"
